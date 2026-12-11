package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record SesionDetalleDto(
        int idSesion,
        String nombre,
        String estado,
        int idDiscoteca,
        String discoteca,
        int idSala,
        String sala,
        Instant inicioProgramado,
        Instant fechaInicioReal,
        Instant fechaFinReal,
        Instant expiracionCodigo,
        String dj,
        int participantesActivos,
        int propuestasAbiertas,
        int enCola) {
}
