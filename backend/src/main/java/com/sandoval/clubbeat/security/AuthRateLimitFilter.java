package com.sandoval.clubbeat.security;

import tools.jackson.databind.ObjectMapper;

import java.util.Set;

/**
 * Límite fijo por IP y minuto para registro y login. El objetivo es frenar
 * fuerza bruta, no repartir cuota entre usuarios legítimos.
 */
public class AuthRateLimitFilter extends IpRateLimitFilter {

    private static final Set<String> RUTAS = Set.of("/api/auth/registro", "/api/auth/login");

    public AuthRateLimitFilter(ObjectMapper mapper, int limitePorMinuto) {
        super(mapper, limitePorMinuto, RUTAS,
                "Ha superado el límite de intentos de autenticación. Intente de nuevo en unos segundos.",
                "clubbeat.auth.limite-por-minuto");
    }
}
