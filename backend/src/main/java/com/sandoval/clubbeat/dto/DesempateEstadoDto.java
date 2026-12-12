package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record DesempateEstadoDto(
        int idRonda,
        String estado,
        Instant fechaApertura,
        Instant fechaCierre,
        Instant fechaCierrePrevista,
        int segundosRestantes) {
}
