package com.sandoval.clubbeat.dto;

public record CancionDto(
        int idCancion,
        String titulo,
        String artista,
        String version,
        String genero,
        Integer duracionSegundos) {
}
