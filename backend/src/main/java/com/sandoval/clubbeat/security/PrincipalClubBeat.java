package com.sandoval.clubbeat.security;

import java.util.List;

/**
 * Identidad mínima que viaja en el token. Los permisos de negocio se revalidan
 * contra la base en cada operación; este principal no es una fuente de verdad.
 */
public record PrincipalClubBeat(
        int idUsuario,
        String nombre,
        String correo,
        boolean administradorGeneral,
        List<MembresiaToken> membresias) {
}
