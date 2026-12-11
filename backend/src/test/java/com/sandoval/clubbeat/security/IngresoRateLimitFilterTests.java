package com.sandoval.clubbeat.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IngresoRateLimitFilterTests {

    private static final String RUTA = "/api/sesiones/ingresar";

    @Test
    void bloqueaElCanjeQueExcedeElLimite() throws Exception {
        IngresoRateLimitFilter filtro = new IngresoRateLimitFilter(
                JsonMapper.builder().build(), 1);

        ejecutar(filtro, RUTA, "10.0.0.7");

        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(peticion(RUTA, "10.0.0.7"), respuesta, new MockFilterChain());

        assertEquals(429, respuesta.getStatus());
        assertTrue(respuesta.getContentType().startsWith("application/problem+json"));
        assertNotNull(respuesta.getHeader("Retry-After"));
        assertTrue(respuesta.getContentAsString().contains("demasiadas_solicitudes"));
    }

    @Test
    void soloVigilaElCanjeDeCodigos() throws Exception {
        IngresoRateLimitFilter filtro = new IngresoRateLimitFilter(
                JsonMapper.builder().build(), 1);

        ejecutar(filtro, "/api/sesiones", "10.0.0.8");
        ejecutar(filtro, "/api/auth/login", "10.0.0.8");
        ejecutar(filtro, RUTA, "10.0.0.8");
    }

    private static void ejecutar(IngresoRateLimitFilter filtro, String ruta, String ip)
            throws Exception {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(peticion(ruta, ip), respuesta, new MockFilterChain());
        assertEquals(200, respuesta.getStatus());
    }

    private static MockHttpServletRequest peticion(String ruta, String ip) {
        MockHttpServletRequest peticion = new MockHttpServletRequest("POST", ruta);
        peticion.setRemoteAddr(ip);
        return peticion;
    }
}
