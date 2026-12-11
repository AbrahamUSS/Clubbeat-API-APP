package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record MiParticipacionDto(
        int idParticipacion,
        String estado,
        Instant fechaIngreso,
        Instant fechaSalida) {
}
