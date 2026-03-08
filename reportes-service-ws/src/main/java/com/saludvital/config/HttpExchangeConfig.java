package com.saludvital.config;

import com.saludvital.client.CitaClient;
import com.saludvital.client.MedicoClient;
import com.saludvital.client.PacienteClient;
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
 * Registra los clientes HttpExchange usando RestClient + LoadBalancer (Eureka lb://).
 *
 * ── Timeouts aplicados (TimeLimiter efectivo para llamadas síncronas) ──────
 *  · connectTimeout: tiempo máximo para establecer conexión TCP al servicio
 *  · readTimeout: tiempo máximo para recibir la respuesta completa
 *
 *  Para llamadas síncronas con RestClient, estos son el equivalente del
 *  @TimeLimiter de Resilience4j (que requiere CompletableFuture/Mono).
 *
 * ── Trazabilidad ──────────────────────────────────────────────────────────
 *  Cada request agrega X-Source-Service para identificar el origen en logs.
 */
@Configuration
public class HttpExchangeConfig {

    @Value("${app.http-client.connect-timeout-ms:2000}")
    private int connectTimeoutMs;

    @Value("${app.http-client.read-timeout-ms:4000}")
    private int readTimeoutMs;

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        HttpClient jdkClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdkClient);
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return RestClient.builder().requestFactory(factory);
    }

    @Bean
    public CitaClient citaClient(RestClient.Builder builder) {
        RestClient restClient = builder
                .baseUrl("http://cita-service-ws")
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Source-Service", "reportes-service-ws");
                    return execution.execute(request, body);
                })
                .build();
        return HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(CitaClient.class);
    }

    @Bean
    public MedicoClient medicoClient(RestClient.Builder builder) {
        RestClient restClient = builder
                .baseUrl("http://medico-service-ws")
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Source-Service", "reportes-service-ws");
                    return execution.execute(request, body);
                })
                .build();
        return HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(MedicoClient.class);
    }

    @Bean
    public PacienteClient pacienteClient(RestClient.Builder builder) {
        RestClient restClient = builder
                .baseUrl("http://paciente-service-ws")
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().set("X-Source-Service", "reportes-service-ws");
                    return execution.execute(request, body);
                })
                .build();
        return HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(PacienteClient.class);
    }
}
