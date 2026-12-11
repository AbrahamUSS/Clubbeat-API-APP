package com.sandoval.clubbeat.dto;

public record DjSalaDto(
        int idSala,
        String nombreSala,
        boolean salaActiva,
        Integer idMembresiaDJ,
        Integer idUsuarioDJ,
        String nombreDJ,
        String correoDJ) {
}
