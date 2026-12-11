package com.sandoval.clubbeat.dto;

public record IngresoResponse(
        int idSesion,
        String nombreSesion,
        int idParticipacion,
        boolean esReingreso) {
}
