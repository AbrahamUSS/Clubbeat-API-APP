package com.sandoval.clubbeat.security;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.time.Instant;

final class ProblemasHttp {

    private ProblemasHttp() {
    }

    static ProblemDetail construir(HttpStatus estado, String codigo, String titulo,
            String detalle, String ruta) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado, detalle);
        problema.setTitle(titulo);
        problema.setType(URI.create("https://clubbeat/errores/" + codigo));
        if (ruta != null && !ruta.isBlank()) {
            problema.setInstance(URI.create(ruta));
        }
        problema.setProperty("codigo", codigo);
        problema.setProperty("fecha", Instant.now().toString());
        return problema;
    }

    static void escribir(ObjectMapper mapper, HttpServletResponse response, HttpStatus estado,
            ProblemDetail problema) throws IOException {
        response.setStatus(estado.value());
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        mapper.writeValue(response.getOutputStream(), problema);
    }
}
