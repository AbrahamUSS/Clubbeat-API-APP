package com.sandoval.clubbeat.dto;

public record SalaDto(
        int idSala,
        int idDiscoteca,
        String nombre,
        String descripcion,
        boolean activa,
        int sesionesEnCurso) {
}
