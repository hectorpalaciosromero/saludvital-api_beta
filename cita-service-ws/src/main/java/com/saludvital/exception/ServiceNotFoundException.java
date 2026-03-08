package com.saludvital.exception;

/**
 * Excepción de negocio (4xx) que NO debe ser reintentada por Resilience4j.
 *
 * Lanzada cuando un recurso remoto no existe (HTTP 404).
 * El Circuit Breaker y el Retry están configurados para ignorar esta excepción,
 * ya que un 404 es un error de lógica de negocio, no un fallo de infraestructura.
 */
public class ServiceNotFoundException extends RuntimeException {

    private final String service;
    private final Long resourceId;

    public ServiceNotFoundException(String service, Long resourceId) {
        super("Recurso no encontrado en " + service + " con id=" + resourceId);
        this.service = service;
        this.resourceId = resourceId;
    }

    public ServiceNotFoundException(String service, String message) {
        super("[" + service + "] " + message);
        this.service = service;
        this.resourceId = null;
    }

    public String getService() { return service; }
    public Long getResourceId() { return resourceId; }
}
