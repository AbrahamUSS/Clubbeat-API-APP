package com.sandoval.clubbeat.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper mapper;

    public RestAccessDeniedHandler(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {

        ProblemDetail problema = ProblemasHttp.construir(HttpStatus.FORBIDDEN, "prohibido",
                "Prohibido", "No tiene permiso para realizar esta operación.",
                request.getRequestURI());

        ProblemasHttp.escribir(mapper, response, HttpStatus.FORBIDDEN, problema);
    }
}
