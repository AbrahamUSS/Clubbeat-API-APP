package com.sandoval.clubbeat.dto;

public record CrearCancionRequest(
        String titulo,
        String artista,
        String version,
        String genero,
        Integer duracionSegundos) {
}
