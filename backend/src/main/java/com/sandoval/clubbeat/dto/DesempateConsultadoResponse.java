package com.sandoval.clubbeat.dto;

import java.util.List;

public record DesempateConsultadoResponse(
        DesempateEstadoDto ronda,
        List<DesempateVotoDetalleDto> candidatas) {
}
