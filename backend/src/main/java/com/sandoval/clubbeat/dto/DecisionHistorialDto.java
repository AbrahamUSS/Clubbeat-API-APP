package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record DecisionHistorialDto(
        long idDecision,
        int idPropuesta,
        String titulo,
        String artista,
        String accion,
        String estadoAnterior,
        String estadoNuevo,
        String motivo,
        Instant fechaDecision,
        String dj) {
}
