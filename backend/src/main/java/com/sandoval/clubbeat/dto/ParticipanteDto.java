package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record ParticipanteDto(
        int idParticipacion,
        int idUsuario,
        String nombre,
        String estado,
        Instant fechaIngreso,
        Instant fechaSalida) {
}
