package com.sandoval.clubbeat.dto;

public record DesempateResultadoDto(
        int idSesion,
        int idRonda,
        int idPropuesta,
        String titulo,
        String artista,
        int votos,
        boolean ganadora) {
}
