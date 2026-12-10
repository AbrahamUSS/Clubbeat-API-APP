package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record SesionResponse(String token, Instant expira, UsuarioDto usuario) {
}
