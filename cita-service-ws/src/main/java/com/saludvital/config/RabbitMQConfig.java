package com.saludvital.config;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de RabbitMQ para cita-service-ws (publisher).
 *
 * ── Tracing AMQP ─────────────────────────────────────────────────────────
 * setObservationEnabled(true): al publicar un mensaje, el RabbitTemplate
 * inyecta el header W3C 'traceparent' con el traceId del span actual.
 * El consumer (notificaciones-service-ws) extrae ese header y continúa
 * la misma traza distribuida, visible end-to-end en Zipkin.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "salud.exchange";

    @Bean
    public DirectExchange saludExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        // Propaga el contexto de traza (traceId/spanId) en los headers AMQP
        template.setObservationEnabled(true);
        return template;
    }
}
