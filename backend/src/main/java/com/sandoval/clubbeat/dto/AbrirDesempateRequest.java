package com.sandoval.clubbeat.dto;

import java.util.List;

/**
 * Sin {@code idPropuestas} el servidor detecta automáticamente el empate más
 * alto entre las propuestas aprobadas y con votación abierta.
 */
public record AbrirDesempateRequest(List<Integer> idPropuestas) {
}
