package com.saludvital.service;

import java.util.List;
import java.util.Map;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

import com.saludvital.Cita;
import com.saludvital.client.MedicoHttpClient;
import com.saludvital.dto.CitaDTO;
import com.saludvital.dto.CitaEstadoRequest;
import com.saludvital.dto.CitaRequest;
import com.saludvital.enums.EstadoCita;
import com.saludvital.exception.ServiceNotFoundException;
import com.saludvital.messaging.CitaEventPublisher;
import com.saludvital.respository.CitaRepository;

import jakarta.transaction.Transactional;

/**
 * Servicio de negocio para Citas.
 *
 * ── Resiliencia inter-servicio ──────────────────────────────────────────
 *
 * El método {@link #obtenerNombreMedico(Long)} llama síncronamente a
 * medico-service-ws y está protegido con dos capas de Resilience4j:
 *
 * 1. @Retry(name = "medicoClient")
 * Reintenta hasta 3 veces con backoff exponencial (300ms → 600ms → 1200ms)
 * solo para errores de red/IOException. Los errores 4xx no se reintentan.
 *
 * 2. @CircuitBreaker(name = "medicoClient", fallbackMethod = "...")
 * Si tras los reintentos el servicio sigue fallando, el CB lleva la cuenta.
 * Al superar el failureRateThreshold (50% en 10 llamadas) el circuito se
 * ABRE y el fallback se invoca directamente sin llamar al servicio.
 * Tras 20s pasa a HALF-OPEN para probar recuperación.
 *
 * Orden de ejecución (anotaciones de afuera hacia adentro):
 * CircuitBreaker → Retry → [llamada real]
 * Si Retry falla todos los intentos → CircuitBreaker registra el fallo.
 *
 * ── Verificación del Circuit Breaker ────────────────────────────────────
 * Para comprobar el estado del CB sin herramientas externas:
 *
 * GET http://localhost:8010/actuator/circuitbreakers
 * GET http://localhost:8010/actuator/circuitbreakerevents/medicoClient
 * GET http://localhost:8010/actuator/health
 *
 * Para forzar la apertura: detén medico-service-ws en Docker y llama
 * GET /api/citas (al menos 5 veces). El campo "nombreMedico" en los
 * DTOs pasará a mostrar el mensaje de fallback y el CB abrirá.
 */
@Service
public class CitaService {

    private static final Logger log = LoggerFactory.getLogger(CitaService.class);

    private final CitaRepository citaRepository;
    private final CitaEventPublisher publisher;
    private final MedicoHttpClient medicoHttpClient;

    public CitaService(CitaRepository citaRepository,
            CitaEventPublisher publisher,
            MedicoHttpClient medicoHttpClient) {
        this.citaRepository = citaRepository;
        this.publisher = publisher;
        this.medicoHttpClient = medicoHttpClient;
    }

    // ═══════════════════════════════════════════════════════════════════
    // CRUD de Citas (sin llamadas inter-servicio — resiliencia no aplica)
    // ═══════════════════════════════════════════════════════════════════

    public List<CitaDTO> findAll() {
        return citaRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public CitaDTO findById(Long id) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada con id: " + id));
        return toDTO(cita);
    }

    @Transactional
    public CitaDTO create(CitaRequest request) {
        Cita cita = new Cita();
        cita.setFecha(request.fecha());
        cita.setHora(request.hora());
        cita.setMotivo(request.motivo());
        cita.setEstado(EstadoCita.PROGRAMADA);
        cita.setPacienteId(request.pacienteId());
        cita.setMedicoId(request.medicoId());

        Cita saved = citaRepository.save(cita);
        publisher.publicarCitaCreada(saved.getId(), saved.getPacienteId(), saved.getMedicoId());
        return toDTO(saved);
    }

    @Transactional
    public CitaDTO update(Long id, CitaRequest request) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada con id: " + id));
        cita.setFecha(request.fecha());
        cita.setHora(request.hora());
        cita.setMotivo(request.motivo());
        return toDTO(citaRepository.save(cita));
    }

    @Transactional
    public CitaDTO actualizarEstado(Long id, CitaEstadoRequest request) {
        Cita cita = citaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cita no encontrada con id: " + id));

        EstadoCita nuevoEstado = request.estado();
        if (nuevoEstado != EstadoCita.COMPLETADA && nuevoEstado != EstadoCita.CANCELADA) {
            throw new IllegalArgumentException("Solo se permite cambiar a COMPLETADA o CANCELADA");
        }

        if (cita.getEstado() != EstadoCita.PROGRAMADA) {
            throw new IllegalStateException("Solo se pueden cambiar citas en estado PROGRAMADA");
        }

        cita.setEstado(nuevoEstado);
        return toDTO(citaRepository.save(cita));
    }

    @Transactional
    public void delete(Long id) {
        if (!citaRepository.existsById(id)) {
            throw new RuntimeException("Cita no encontrada con id: " + id);
        }
        citaRepository.deleteById(id);
    }

    // ═══════════════════════════════════════════════════════════════════
    // ENRIQUECIMIENTO DEL DTO — llamada a medico-service-ws
    // Protegida con Retry + Circuit Breaker (apilados)
    // ═══════════════════════════════════════════════════════════════════

    private CitaDTO toDTO(Cita c) {
        String nombreMedico = obtenerNombreMedico(c.getMedicoId());
        return new CitaDTO(
                c.getId(),
                c.getFecha(),
                c.getHora(),
                c.getPacienteId(),
                c.getMedicoId(),
                nombreMedico,
                c.getMotivo(),
                c.getEstado());
    }

    /**
     * Llama a medico-service-ws con dos niveles de resiliencia:
     *
     * · @Retry: hasta 3 intentos, backoff exponencial 300ms → 600ms → 1200ms.
     * Solo reintenta errores de red (ResourceAccessException / IOException).
     * Los 404 (ServiceNotFoundException / HttpClientErrorException) se ignoran.
     *
     * · @CircuitBreaker: si Retry no resuelve el fallo, el CB registra el error.
     * Al 50% de fallos el circuito ABRE: invoca fallbackMethod directamente.
     * Después de 20s pasa a HALF-OPEN y permite 3 calls de prueba.
     *
     * Orden de ejecución (exterior → interior): CircuitBreaker → Retry → llamada
     */
    @CircuitBreaker(name = "medicoClient", fallbackMethod = "obtenerNombreMedicoFallback")
    @Retry(name = "medicoClient", fallbackMethod = "obtenerNombreMedicoFallback")
    public String obtenerNombreMedico(Long medicoId) {
        if (medicoId == null)
            return null;
        try {
            Map<String, Object> medico = medicoHttpClient.obtenerMedicoPorId(medicoId);
            String nombre = (String) medico.get("nombre");
            String apellido = (String) medico.get("apellido");
            return ((nombre != null ? nombre : "") + " " + (apellido != null ? apellido : "")).trim();
        } catch (HttpClientErrorException.NotFound ex) {
            // 404 no es un fallo de infraestructura — no abre el CB
            throw new ServiceNotFoundException("medico-service-ws", medicoId);
        }
    }

    /**
     * Fallback contextual: informa el estado del CB en el campo nombreMedico.
     *
     * El mensaje distingue si es un fallo de negocio (médico no encontrado)
     * vs un fallo de infraestructura (servicio caído / circuito abierto).
     */
    public String obtenerNombreMedicoFallback(Long medicoId, ServiceNotFoundException ex) {
        log.debug("[CB-fallback] Médico {} no encontrado en medico-service-ws", medicoId);
        return "Médico ID:" + medicoId + " (no encontrado)";
    }

    public String obtenerNombreMedicoFallback(Long medicoId, Exception ex) {
        log.warn("[CB-fallback] medico-service-ws no disponible — medicoId={}, causa={}",
                medicoId, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        // "degraded" indica al frontend que el dato es parcial, no erróneo
        return "Médico ID:" + medicoId + " ⚠ info no disponible (servicio médico caído)";
    }
}
