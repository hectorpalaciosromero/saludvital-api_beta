package com.saludvital.service;

import com.saludvital.client.CitaClient;
import com.saludvital.client.MedicoClient;
import com.saludvital.client.PacienteClient;
import com.saludvital.dto.CitaDTO;
import com.saludvital.dto.MedicoDTO;
import com.saludvital.dto.PacienteDTO;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Capa de acceso a datos remotos para reportes-service-ws.
 *
 * Agrupa todas las llamadas a otros microservicios aplicando los
 * patrones de resiliencia de Resilience4j:
 *
 *  ┌───────────────────────────────────────────────────────────────────┐
 *  │  Patrón         │ Instancia CB  │ Fallback                        │
 *  ├─────────────────┼───────────────┼─────────────────────────────────┤
 *  │ GET /api/citas  │ citaClient    │ lista vacía (reporte parcial)   │
 *  │ GET /api/medicos│ medicoClientR │ Optional.empty() (campo omitido)│
 *  │ GET /api/pacs.  │ pacienteClientR│ Optional.empty()               │
 *  └─────────────────┴───────────────┴─────────────────────────────────┘
 *
 * Flujo de resiliencia por llamada:
 *   CircuitBreaker → Retry (backoff exponencial) → [llamada real]
 *   Si Retry agota intentos → CB registra fallo
 *   Si CB supera threshold (50%) → circuito OPEN → fallback directo
 *
 * ── Cómo verificar el Circuit Breaker ───────────────────────────────
 *  1. Detén cita-service-ws en Docker:
 *     docker compose stop cita-service-ws
 *
 *  2. Llama al endpoint de reportes (≥5 veces):
 *     GET http://localhost:8001/api/reportes
 *
 *  3. Observa el CB en los siguientes endpoints de reportes-service-ws:
 *     GET http://localhost:8090/actuator/health          → estado "circuitBreakers"
 *     GET http://localhost:8090/actuator/circuitbreakers → metrics de cada CB
 *     GET http://localhost:8090/actuator/circuitbreakerevents/citaClient → historial
 *
 *  4. Reinicia el servicio y observa la transición OPEN → HALF-OPEN → CLOSED:
 *     docker compose start cita-service-ws
 */
@Service
public class ReportesClientService {

    private static final Logger log = LoggerFactory.getLogger(ReportesClientService.class);

    private final CitaClient citaClient;
    private final MedicoClient medicoClient;
    private final PacienteClient pacienteClient;

    public ReportesClientService(CitaClient citaClient,
                                 MedicoClient medicoClient,
                                 PacienteClient pacienteClient) {
        this.citaClient = citaClient;
        this.medicoClient = medicoClient;
        this.pacienteClient = pacienteClient;
    }

    // ═══════════════════════════════════════════════════════════════════
    //  CITAS — protegido con citaClient (nombre de CB e instancia Retry)
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Lista todas las citas para incluirlas en reportes.
     * Retry: 3 intentos, 300ms → 600ms → 1200ms (backoff x2).
     * Fallback: lista vacía — el reporte se genera con sección de citas vacía.
     */
    @CircuitBreaker(name = "citaClient", fallbackMethod = "listarCitasFallback")
    @Retry(name = "citaClient", fallbackMethod = "listarCitasFallback")
    public List<CitaDTO> listarCitas() {
        log.debug("[reportes] Consultando citas a cita-service-ws");
        return citaClient.listarCitas();
    }

    @CircuitBreaker(name = "citaClient", fallbackMethod = "obtenerCitaFallback")
    @Retry(name = "citaClient", fallbackMethod = "obtenerCitaFallback")
    public Optional<CitaDTO> obtenerCita(Long id) {
        try {
            return Optional.of(citaClient.obtenerCita(id));
        } catch (HttpClientErrorException.NotFound ex) {
            log.debug("[reportes] Cita {} no encontrada en cita-service-ws", id);
            return Optional.empty();
        }
    }

    /** Fallback: reporte con sección de citas vacía y advertencia. */
    public List<CitaDTO> listarCitasFallback(Exception ex) {
        log.warn("[CB citaClient] cita-service-ws no disponible — generando reporte sin citas. Causa: {}",
                ex.getClass().getSimpleName());
        return Collections.emptyList();
    }

    public Optional<CitaDTO> obtenerCitaFallback(Long id, Exception ex) {
        log.warn("[CB citaClient] cita-service-ws no disponible para cita id={}. Causa: {}", id,
                ex.getClass().getSimpleName());
        return Optional.empty();
    }

    // ═══════════════════════════════════════════════════════════════════
    //  MÉDICOS — protegido con medicoClientR
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Obtiene todos los médicos para cruzar datos en reportes.
     * Retry: 2 intentos con backoff exponencial.
     * Fallback: lista vacía — el reporte omite datos de médico.
     */
    @CircuitBreaker(name = "medicoClientR", fallbackMethod = "listarMedicosFallback")
    @Retry(name = "medicoClientR", fallbackMethod = "listarMedicosFallback")
    public List<MedicoDTO> listarMedicos() {
        log.debug("[reportes] Consultando médicos a medico-service-ws");
        return medicoClient.listarMedicos();
    }

    @CircuitBreaker(name = "medicoClientR", fallbackMethod = "obtenerMedicoFallback")
    @Retry(name = "medicoClientR", fallbackMethod = "obtenerMedicoFallback")
    public Optional<MedicoDTO> obtenerMedico(Long id) {
        try {
            return Optional.of(medicoClient.obtenerMedico(id));
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        }
    }

    public List<MedicoDTO> listarMedicosFallback(Exception ex) {
        log.warn("[CB medicoClientR] medico-service-ws no disponible — reporte sin datos de médico. Causa: {}",
                ex.getClass().getSimpleName());
        return Collections.emptyList();
    }

    public Optional<MedicoDTO> obtenerMedicoFallback(Long id, Exception ex) {
        log.warn("[CB medicoClientR] medico-service-ws no disponible para médico id={}. Causa: {}", id,
                ex.getClass().getSimpleName());
        return Optional.empty();
    }

    // ═══════════════════════════════════════════════════════════════════
    //  PACIENTES — protegido con pacienteClientR
    // ═══════════════════════════════════════════════════════════════════

    @CircuitBreaker(name = "pacienteClientR", fallbackMethod = "listarPacientesFallback")
    @Retry(name = "pacienteClientR", fallbackMethod = "listarPacientesFallback")
    public List<PacienteDTO> listarPacientes() {
        log.debug("[reportes] Consultando pacientes a paciente-service-ws");
        return pacienteClient.listarPacientes();
    }

    @CircuitBreaker(name = "pacienteClientR", fallbackMethod = "obtenerPacienteFallback")
    @Retry(name = "pacienteClientR", fallbackMethod = "obtenerPacienteFallback")
    public Optional<PacienteDTO> obtenerPaciente(Long id) {
        try {
            return Optional.of(pacienteClient.obtenerPaciente(id));
        } catch (HttpClientErrorException.NotFound ex) {
            return Optional.empty();
        }
    }

    public List<PacienteDTO> listarPacientesFallback(Exception ex) {
        log.warn("[CB pacienteClientR] paciente-service-ws no disponible — reporte sin datos de paciente. Causa: {}",
                ex.getClass().getSimpleName());
        return Collections.emptyList();
    }

    public Optional<PacienteDTO> obtenerPacienteFallback(Long id, Exception ex) {
        log.warn("[CB pacienteClientR] paciente-service-ws no disponible para paciente id={}. Causa: {}", id,
                ex.getClass().getSimpleName());
        return Optional.empty();
    }
}
