package com.sandoval.clubbeat.dto;

import java.time.Instant;
import java.util.List;

public record DesempateAbiertoResponse(
        int idRonda,
        Instant fechaCierrePrevista,
        List<DesempateCandidataDto> candidatas) {
}
