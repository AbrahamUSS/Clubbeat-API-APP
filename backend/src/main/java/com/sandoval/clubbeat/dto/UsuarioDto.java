package com.sandoval.clubbeat.dto;

import java.util.List;

public record UsuarioDto(
        int idUsuario,
        String nombre,
        String correo,
        boolean esAdministradorGeneral,
        List<MembresiaDto> membresias) {
}
