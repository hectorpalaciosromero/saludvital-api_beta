package com.saludvital.config;

import com.saludvital.client.MedicoHttpClient;
import com.saludvital.client.PacienteHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import org.springframework.web.client.support.RestClientAdapter;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Configura los clientes HttpExchange (declarativos) para consumir otros microservicios
 * vía Eureka Load Balancer (lb:// scheme).
 *
 * ── Resiliencia de transporte ─────────────────────────────────────────────
 *  • connectTimeout: tiempo máximo para establecer conexión TCP
 *  • readTimeout: tiempo máximo para recibir la respuesta completa
 *  Estos son el "TimeLimiter de bajo nivel" para llamadas síncronas.
 *  Resilience4j @TimeLimiter funciona sobre CompletableFuture; aquí el timeout
 *  del RestClient actúa de forma equivalente para llamadas bloqueantes.
 *
 * ── Circuit Breaker y Retry ───────────────────────────────────────────────
 *  Se configuran con anotaciones @CircuitBreaker y @Retry en la capa Service,
 *  tomando los parámetros de application.properties vía config-server.
 *
 * ── Trazabilidad ─────────────────────────────────────────────────────────
 *  Cada petición añade el header X-Source-Service para identificar el origen
 *  en los logs de servicios destino.
 */
@Configuration
public class HttpExchangeConfig {

    @Value("${app.http-client.connect-timeout-ms:2000}")
    private int connectTimeoutMs;

    @Value("${app.http-client.read-timeout-ms:4000}")
    private int readTimeoutMs;

    /**
     * RestClient.Builder con Load Balancer (lb:// → Eureka).
     * DEBE ser @LoadBalanced para que Spring sustituya el host lógico
     * por una instancia real descubierta en Eureka.
     */
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        // Usamos JDK HttpClient para configurar timeout real de conexión y lectura
        HttpClient jdkClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdkClient);
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return RestClient.builder().requestFactory(factory);
    }

    @Bean
    public MedicoHttpClient medicoHttpClient(RestClient.Builder builder) {
        RestClient restClient = builder
                .baseUrl("http://medico-service-ws")
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Source-Service", "cita-service-ws");
                    return execution.execute(request, body);
                })
                .build();
        return HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(MedicoHttpClient.class);
    }

    @Bean
    public PacienteHttpClient pacienteHttpClient(RestClient.Builder builder) {
        RestClient restClient = builder
                .baseUrl("http://paciente-service-ws")
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Source-Service", "cita-service-ws");
                    return execution.execute(request, body);
                })
                .build();
        return HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(PacienteHttpClient.class);
    }
}
