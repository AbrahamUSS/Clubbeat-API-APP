package com.sandoval.clubbeat.dto;

import java.time.Instant;
import java.util.Map;

/**
 * Sobre único de los eventos en vivo. El panel escucha
 * {@code /topic/sesion/{idSesion}} y despacha por {@code tipo}.
 */
public record EventoSesion(
        String tipo,
        int idSesion,
        Instant fecha,
        Map<String, Object> datos) {
}
