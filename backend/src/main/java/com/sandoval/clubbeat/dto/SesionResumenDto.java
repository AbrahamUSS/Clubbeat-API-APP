package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record SesionResumenDto(
        int idSesion,
        String nombre,
        String estado,
        int idSala,
        String sala,
        Instant inicioProgramado,
        Instant fechaInicioReal,
        Instant fechaFinReal,
        boolean codigoVigente) {
}
