package com.sandoval.clubbeat.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Límite fijo por IP y minuto sobre un conjunto de rutas POST. Es una defensa
 * contra fuerza bruta (credenciales o códigos de acceso), no una cuota de uso.
 */
public abstract class IpRateLimitFilter extends OncePerRequestFilter {

    private static final long VENTANA_MS = 60_000L;
    private static final int MAX_ENTRADAS = 10_000;

    private final ObjectMapper mapper;
    private final int limitePorMinuto;
    private final Set<String> rutas;
    private final String mensaje;
    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();

    protected IpRateLimitFilter(ObjectMapper mapper, int limitePorMinuto, Set<String> rutas,
            String mensaje, String propiedad) {
        if (limitePorMinuto < 1) {
            throw new IllegalArgumentException(propiedad + " debe ser al menos 1.");
        }
        this.mapper = mapper;
        this.limitePorMinuto = limitePorMinuto;
        this.rutas = Set.copyOf(rutas);
        this.mensaje = mensaje;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (!"POST".equalsIgnoreCase(request.getMethod())
                || !rutas.contains(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        long ventanaActual = System.currentTimeMillis() / VENTANA_MS;
        String ip = request.getRemoteAddr() == null ? "desconocida" : request.getRemoteAddr();

        if (ventanas.size() > MAX_ENTRADAS) {
            ventanas.entrySet().removeIf(entrada -> entrada.getValue().ventana() != ventanaActual);
        }

        Ventana ventana = ventanas.compute(ip, (clave, actual) -> {
            if (actual == null || actual.ventana() != ventanaActual) {
                return new Ventana(ventanaActual, 1);
            }
            return new Ventana(ventanaActual, actual.cuenta() + 1);
        });

        if (ventana.cuenta() > limitePorMinuto) {
            long segundosRestantes = 60 - (System.currentTimeMillis() % VENTANA_MS) / 1000;
            ProblemDetail problema = ProblemasHttp.construir(HttpStatus.TOO_MANY_REQUESTS,
                    "demasiadas_solicitudes", "Demasiadas solicitudes", mensaje,
                    request.getRequestURI());
            response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(Math.max(1, segundosRestantes)));
            ProblemasHttp.escribir(mapper, response, HttpStatus.TOO_MANY_REQUESTS, problema);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private record Ventana(long ventana, int cuenta) {
    }
}
