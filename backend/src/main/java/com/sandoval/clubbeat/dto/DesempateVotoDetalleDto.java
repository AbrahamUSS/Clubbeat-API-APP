package com.sandoval.clubbeat.dto;

public record DesempateVotoDetalleDto(
        int idPropuesta,
        String titulo,
        String artista,
        int votos,
        boolean miVoto,
        boolean ganadora) {
}
