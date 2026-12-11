package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record CodigoAccesoResponse(String codigo, Instant expira) {
}
