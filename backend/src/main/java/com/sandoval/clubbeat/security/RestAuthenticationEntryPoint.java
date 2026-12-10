package com.sandoval.clubbeat.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper mapper;

    public RestAuthenticationEntryPoint(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException authException) throws IOException {

        String detalle = (String) request.getAttribute(JwtAuthenticationFilter.ATRIBUTO_ERROR);
        if (detalle == null) {
            detalle = "Se requiere un token válido para acceder a este recurso.";
        }

        ProblemDetail problema = ProblemasHttp.construir(HttpStatus.UNAUTHORIZED, "no_autorizado",
                "No autorizado", detalle, request.getRequestURI());

        response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        ProblemasHttp.escribir(mapper, response, HttpStatus.UNAUTHORIZED, problema);
    }
}
