package com.saludvital.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO de Cita tal como lo serializa cita-service-ws.
 *
 * Anotado con @JsonIgnoreProperties para tolerar campos adicionales que
 * cita-service-ws pueda añadir en el futuro sin romper la deserialización.
 *
 * Campos que puede tener el JSON remoto:
 *   id, fecha, hora, pacienteId, medicoId, nombreMedico, motivo, estado
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CitaDTO {

    private Long id;
    private LocalDate fecha;
    private LocalTime hora;
    private Long pacienteId;
    private Long medicoId;
    private String nombreMedico;
    private String motivo;
    private String estado;   // String para no acoplar el enum de cita-service-ws

    // ── Constructores ─────────────────────────────────────────────────────
    public CitaDTO() {}

    // ── Getters / Setters ─────────────────────────────────────────────────
    public Long getId()               { return id; }
    public void setId(Long id)        { this.id = id; }

    public LocalDate getFecha()             { return fecha; }
    public void setFecha(LocalDate fecha)   { this.fecha = fecha; }

    public LocalTime getHora()              { return hora; }
    public void setHora(LocalTime hora)     { this.hora = hora; }

    public Long getPacienteId()                 { return pacienteId; }
    public void setPacienteId(Long pacienteId)  { this.pacienteId = pacienteId; }

    public Long getMedicoId()                   { return medicoId; }
    public void setMedicoId(Long medicoId)      { this.medicoId = medicoId; }

    public String getNombreMedico()                     { return nombreMedico; }
    public void setNombreMedico(String nombreMedico)    { this.nombreMedico = nombreMedico; }

    public String getMotivo()                   { return motivo; }
    public void setMotivo(String motivo)        { this.motivo = motivo; }

    public String getEstado()                   { return estado; }
    public void setEstado(String estado)        { this.estado = estado; }
}
