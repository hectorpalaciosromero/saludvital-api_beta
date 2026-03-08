package com.saludvital.messaging;

import com.saludvital.service.NotificacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Consumidor RabbitMQ del servicio de notificaciones.
 *
 * Escucha las colas de todos los microservicios de negocio y genera
 * una notificación por cada evento recibido. Esto cierra el ciclo
 * publish → consume que los publishers de cada microservicio inician.
 *
 * Colas supervisadas:
 *   - cola-cita-eventos        (cita-service-ws)
 *   - cola-paciente-eventos    (paciente-service-ws)
 *   - cola-medico-eventos      (medico-service-ws)
 *   - cola-medicamento-eventos (gestion-medicamentos-ws)
 *   - cola-reporte-eventos     (reportes-service-ws)
 */
@Component
public class NotificacionConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificacionConsumer.class);

    private final NotificacionService notificacionService;

    public NotificacionConsumer(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CITAS
    // ─────────────────────────────────────────────────────────────────────────

    @RabbitListener(queues = "${app.rabbitmq.queue.cita:cola-cita-eventos}")
    public void consumirEventoCita(Map<String, Object> evento) {
        try {
            log.info("[RabbitMQ][cita] Evento recibido: {}", evento);
            String accion   = obtenerString(evento, "accion");
            String citaId   = obtenerString(evento, "citaId");
            String destinatario = "sistema@saludvital.com";
            String mensaje  = String.format("Evento de cita '%s' procesado — CitaId: %s", accion, citaId);
            notificacionService.procesarNotificacion(destinatario, mensaje, "CITA");
        } catch (Exception e) {
            log.error("[RabbitMQ][cita] Error procesando evento: {}", e.getMessage(), e);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // PACIENTES
    // ─────────────────────────────────────────────────────────────────────────

    @RabbitListener(queues = "${app.rabbitmq.queue.paciente:cola-paciente-eventos}")
    public void consumirEventoPaciente(Map<String, Object> evento) {
        try {
            log.info("[RabbitMQ][paciente] Evento recibido: {}", evento);
            String accion     = obtenerString(evento, "accion");
            String pacienteId = obtenerString(evento, "pacienteId");
            String destinatario = "sistema@saludvital.com";
            String mensaje = String.format("Evento de paciente '%s' procesado — PacienteId: %s", accion, pacienteId);
            notificacionService.procesarNotificacion(destinatario, mensaje, "PACIENTE");
        } catch (Exception e) {
            log.error("[RabbitMQ][paciente] Error procesando evento: {}", e.getMessage(), e);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // MÉDICOS
    // ─────────────────────────────────────────────────────────────────────────

    @RabbitListener(queues = "${app.rabbitmq.queue.medico:cola-medico-eventos}")
    public void consumirEventoMedico(Map<String, Object> evento) {
        try {
            log.info("[RabbitMQ][medico] Evento recibido: {}", evento);
            String accion   = obtenerString(evento, "accion");
            String medicoId = obtenerString(evento, "medicoId");
            String destinatario = "sistema@saludvital.com";
            String mensaje  = String.format("Evento de médico '%s' procesado — MedicoId: %s", accion, medicoId);
            notificacionService.procesarNotificacion(destinatario, mensaje, "MEDICO");
        } catch (Exception e) {
            log.error("[RabbitMQ][medico] Error procesando evento: {}", e.getMessage(), e);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // MEDICAMENTOS
    // ─────────────────────────────────────────────────────────────────────────

    @RabbitListener(queues = "${app.rabbitmq.queue.medicamento:cola-medicamento-eventos}")
    public void consumirEventoMedicamento(Map<String, Object> evento) {
        try {
            log.info("[RabbitMQ][medicamento] Evento recibido: {}", evento);
            String accion         = obtenerString(evento, "accion");
            String medicamentoId  = obtenerString(evento, "medicamentoId");
            String destinatario   = "sistema@saludvital.com";
            String mensaje = String.format("Evento de medicamento '%s' procesado — MedicamentoId: %s", accion, medicamentoId);
            notificacionService.procesarNotificacion(destinatario, mensaje, "MEDICAMENTO");
        } catch (Exception e) {
            log.error("[RabbitMQ][medicamento] Error procesando evento: {}", e.getMessage(), e);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // REPORTES
    // ─────────────────────────────────────────────────────────────────────────

    @RabbitListener(queues = "${app.rabbitmq.queue.reporte:cola-reporte-eventos}")
    public void consumirEventoReporte(Map<String, Object> evento) {
        try {
            log.info("[RabbitMQ][reporte] Evento recibido: {}", evento);
            String accion    = obtenerString(evento, "accion");
            String reporteId = obtenerString(evento, "reporteId");
            String destinatario = "sistema@saludvital.com";
            String mensaje   = String.format("Evento de reporte '%s' procesado — ReporteId: %s", accion, reporteId);
            notificacionService.procesarNotificacion(destinatario, mensaje, "REPORTE");
        } catch (Exception e) {
            log.error("[RabbitMQ][reporte] Error procesando evento: {}", e.getMessage(), e);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // HELPERS
    // ─────────────────────────────────────────────────────────────────────────

    private String obtenerString(Map<String, Object> map, String key) {
        Object val = map.get(key);
        return val != null ? val.toString() : "N/A";
    }
}
