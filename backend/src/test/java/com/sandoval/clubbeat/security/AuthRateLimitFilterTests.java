package com.sandoval.clubbeat.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthRateLimitFilterTests {

    @Test
    void bloqueaElTercerIntentoCuandoElLimiteEsDos() throws Exception {
        AuthRateLimitFilter filtro = new AuthRateLimitFilter(JsonMapper.builder().build(), 2);

        ejecutar(filtro, "10.0.0.9");
        ejecutar(filtro, "10.0.0.9");

        MockHttpServletRequest peticion = peticion("10.0.0.9");
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(peticion, respuesta, new MockFilterChain());

        assertEquals(429, respuesta.getStatus());
        assertTrue(respuesta.getContentType().startsWith("application/problem+json"));
        assertNotNull(respuesta.getHeader("Retry-After"));
        String cuerpo = respuesta.getContentAsString();
        assertTrue(cuerpo.contains("demasiadas_solicitudes"));
        assertTrue(cuerpo.contains("\"status\":429"));
    }

    @Test
    void separaElLimitePorDireccionIp() throws Exception {
        AuthRateLimitFilter filtro = new AuthRateLimitFilter(JsonMapper.builder().build(), 1);

        ejecutar(filtro, "10.0.0.1");
        ejecutar(filtro, "10.0.0.2");
    }

    private static void ejecutar(AuthRateLimitFilter filtro, String ip) throws Exception {
        MockHttpServletResponse respuesta = new MockHttpServletResponse();
        filtro.doFilter(peticion(ip), respuesta, new MockFilterChain());
        assertEquals(200, respuesta.getStatus());
    }

    private static MockHttpServletRequest peticion(String ip) {
        MockHttpServletRequest peticion = new MockHttpServletRequest("POST", "/api/auth/login");
        peticion.setRemoteAddr(ip);
        return peticion;
    }
}
