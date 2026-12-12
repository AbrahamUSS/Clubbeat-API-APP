package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record PropuestaRankingDto(
        int idPropuesta,
        int idCancion,
        String titulo,
        String artista,
        String estado,
        String estadoVotacion,
        int totalVotos,
        Instant fechaPropuesta,
        int puesto,
        boolean empate) {
}
