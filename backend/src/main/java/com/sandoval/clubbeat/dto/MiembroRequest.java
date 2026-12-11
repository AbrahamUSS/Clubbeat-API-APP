package com.sandoval.clubbeat.dto;

import java.util.List;

public record MiembroRequest(String correo, String rol, List<Integer> idsSalas) {
}
