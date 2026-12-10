package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record PerfilResponse(UsuarioDto usuario, boolean activo, Instant fechaRegistro) {
}
