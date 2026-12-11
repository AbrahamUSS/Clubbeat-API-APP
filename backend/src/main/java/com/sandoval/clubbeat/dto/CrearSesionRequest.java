package com.sandoval.clubbeat.dto;

import java.time.Instant;

public record CrearSesionRequest(int idSala, String nombre, Instant inicioProgramado) {
}
