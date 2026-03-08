package com.saludvital.dto;

import com.saludvital.enums.EstadoCita;

import jakarta.validation.constraints.NotNull;

public record CitaEstadoRequest(
        @NotNull EstadoCita estado) {
}
