package com.sandoval.clubbeat.dto;

import java.util.List;

public record PropuestasResponse(
        List<PropuestaRankingDto> propuestas,
        List<Integer> misVotos) {
}
