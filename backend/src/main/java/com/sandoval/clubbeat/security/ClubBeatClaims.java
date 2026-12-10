package com.sandoval.clubbeat.security;

public final class ClubBeatClaims {

    public static final String ID_USUARIO = "sub";
    public static final String NOMBRE = "nombre";
    public static final String CORREO = "correo";
    public static final String ADMINISTRADOR_GENERAL = "admin_general";
    public static final String MEMBRESIA = "membresia";

    private ClubBeatClaims() {
    }

    /** Formato del claim: "IdDiscoteca|Rol|IdMembresia". */
    public static String formatearMembresia(int idDiscoteca, String rol, int idMembresia) {
        return idDiscoteca + "|" + rol + "|" + idMembresia;
    }
}
