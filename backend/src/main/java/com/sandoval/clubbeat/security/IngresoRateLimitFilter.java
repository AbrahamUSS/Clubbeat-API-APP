package com.sandoval.clubbeat.security;

import tools.jackson.databind.ObjectMapper;

import java.util.Set;

/**
 * Probar códigos de acceso es fuerza bruta: límite bajo por IP para el canje.
 */
public class IngresoRateLimitFilter extends IpRateLimitFilter {

    private static final Set<String> RUTAS = Set.of("/api/sesiones/ingresar");

    public IngresoRateLimitFilter(ObjectMapper mapper, int limitePorMinuto) {
        super(mapper, limitePorMinuto, RUTAS,
                "Ha superado el límite de intentos de ingreso. Intente de nuevo en unos segundos.",
                "clubbeat.auth.ingreso-por-minuto");
    }
}
