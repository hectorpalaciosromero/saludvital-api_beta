package com.saludvital.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de RabbitMQ para notificaciones-service-ws.
 *
 * ── Responsabilidades ───────────────────────────────────────────────────
 *  1. Declarar el exchange, colas y bindings (receptor de todos los eventos)
 *  2. Habilitar setObservationEnabled(true) en RabbitTemplate y ContainerFactory
 *     para propagar el contexto de traza (traceId/spanId) en mensajes AMQP.
 *
 * ── Tracing AMQP ────────────────────────────────────────────────────────
 *  - RabbitTemplate.setObservationEnabled(true):
 *    Al publicar, inyecta el header W3C 'traceparent' con el traceId actual.
 *
 *  - SimpleRabbitListenerContainerFactory.setObservationEnabled(true):
 *    Al consumir con @RabbitListener, extrae el header 'traceparent' y restaura
 *    el contexto de traza → el span del consumer aparece como HIJO del publisher.
 *    En Zipkin verás: cita-service-ws → [rabbit] → notificaciones-service-ws
 *
 * ── Compatible con ───────────────────────────────────────────────────────
 *  Spring AMQP 3.1+ (incluido en Spring Boot 3.x)
 *  micrometer-tracing-bridge-otel en el classpath (ya declarado en pom.xml)
 *  NO requiere Spring Cloud Sleuth (obsoleto desde Spring Boot 3.0)
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "salud.exchange";

    @Value("${app.rabbitmq.queue.medico:cola-medico-eventos}")
    private String queueMedico;
    @Value("${app.rabbitmq.queue.paciente:cola-paciente-eventos}")
    private String queuePaciente;
    @Value("${app.rabbitmq.queue.cita:cola-cita-eventos}")
    private String queueCita;
    @Value("${app.rabbitmq.queue.medicamento:cola-medicamento-eventos}")
    private String queueMedicamento;
    @Value("${app.rabbitmq.queue.reporte:cola-reporte-eventos}")
    private String queueReporte;
    @Value("${app.rabbitmq.queue.notificacion:cola-notificacion-enviada}")
    private String queueNotificacion;

    // ── Exchange ──────────────────────────────────────────────────────────

    @Bean
    public DirectExchange saludExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange saludvitalEventsExchange() {
        return new TopicExchange("saludvital.events", true, false);
    }

    // ── Colas ─────────────────────────────────────────────────────────────

    @Bean public Queue queueMedico()       { return new Queue(queueMedico, true); }
    @Bean public Queue queuePaciente()     { return new Queue(queuePaciente, true); }
    @Bean public Queue queueCita()         { return new Queue(queueCita, true); }
    @Bean public Queue queueMedicamento()  { return new Queue(queueMedicamento, true); }
    @Bean public Queue queueReporte()      { return new Queue(queueReporte, true); }
    @Bean public Queue queueNotificacion() { return new Queue(queueNotificacion, true); }

    // ── Bindings ──────────────────────────────────────────────────────────

    @Bean public Binding bindingMedico(DirectExchange e)      { return BindingBuilder.bind(queueMedico()).to(e).with("medico.evento"); }
    @Bean public Binding bindingPaciente(DirectExchange e)    { return BindingBuilder.bind(queuePaciente()).to(e).with("paciente.evento"); }
    @Bean public Binding bindingCita(DirectExchange e)        { return BindingBuilder.bind(queueCita()).to(e).with("cita.creada"); }
    @Bean public Binding bindingMedicamento(DirectExchange e) { return BindingBuilder.bind(queueMedicamento()).to(e).with("medicamento.evento"); }
    @Bean public Binding bindingReporte(DirectExchange e)     { return BindingBuilder.bind(queueReporte()).to(e).with("reporte.generado"); }
    @Bean public Binding bindingNotificacion(DirectExchange e){ return BindingBuilder.bind(queueNotificacion()).to(e).with("notificacion.enviada"); }

    @Bean
    public Binding bindingNotificacionSaludvital(TopicExchange saludvitalEventsExchange) {
        return BindingBuilder.bind(queueNotificacion()).to(saludvitalEventsExchange).with("notificaciones.envio");
    }

    // ── Converter + Tracing ───────────────────────────────────────────────

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RabbitTemplate con Observation habilitada.
     * Al publicar: inyecta traceparent header → el consumer continúa la traza.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        template.setObservationEnabled(true); // ← tracing AMQP publisher
        return template;
    }

    /**
     * ContainerFactory de @RabbitListener con Observation habilitada.
     * Al consumir: extrae traceparent header → crea span hijo del publisher.
     * El consumer en Zipkin aparece ligado a la traza del servicio que publicó.
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        factory.setObservationEnabled(true); // ← tracing AMQP consumer
        return factory;
    }
}
