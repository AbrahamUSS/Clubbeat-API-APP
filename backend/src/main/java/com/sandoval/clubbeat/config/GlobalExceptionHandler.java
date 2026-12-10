package com.sandoval.clubbeat.config;

import com.sandoval.clubbeat.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ProblemDetail> reglaDeNegocio(ApiException ex, HttpServletRequest request) {
        return responder(ex.getEstado(), ex.getCodigo(), tituloPara(ex.getEstado()),
                ex.getMessage(), Map.of(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validacion(MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        Map<String, String> detalles = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            detalles.put(error.getField(), error.getDefaultMessage());
        }
        return responder(HttpStatus.BAD_REQUEST, "validacion", "Datos inválidos",
                "Datos de entrada inválidos", detalles, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> jsonInvalido(HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, "json_invalido", "Solicitud inválida",
                "El cuerpo de la solicitud no es JSON válido o le faltan campos obligatorios.",
                Map.of(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> argumentoInvalido(IllegalArgumentException ex,
            HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, "solicitud_invalida", "Solicitud inválida",
                ex.getMessage(), Map.of(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> conflictoDeDatos(DataIntegrityViolationException ex,
            HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, "conflicto_datos", "Conflicto de datos",
                "La operación entra en conflicto con datos existentes.", Map.of(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> inesperado(Exception ex, HttpServletRequest request) {
        log.error("Error inesperado en {}", request.getRequestURI(), ex);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "error_interno", "Error interno",
                "Ocurrió un error inesperado.", Map.of(), request);
    }

    private ResponseEntity<ProblemDetail> responder(HttpStatus estado, String codigo, String titulo,
            String detalle, Map<String, String> detalles, HttpServletRequest request) {

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(estado,
                detalle == null || detalle.isBlank() ? titulo : detalle);
        problema.setTitle(titulo);
        problema.setType(URI.create("https://clubbeat/errores/" + codigo));
        problema.setInstance(URI.create(request.getRequestURI()));
        problema.setProperty("codigo", codigo);
        problema.setProperty("fecha", Instant.now().toString());
        if (!detalles.isEmpty()) {
            problema.setProperty("detalles", detalles);
        }

        return ResponseEntity.status(estado)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problema);
    }

    private static String tituloPara(HttpStatus estado) {
        return switch (estado) {
            case BAD_REQUEST -> "Solicitud inválida";
            case UNAUTHORIZED -> "No autorizado";
            case FORBIDDEN -> "Prohibido";
            case NOT_FOUND -> "No encontrado";
            case CONFLICT -> "Conflicto";
            case TOO_MANY_REQUESTS -> "Demasiadas solicitudes";
            default -> estado.is5xxServerError() ? "Error interno" : "Regla de negocio";
        };
    }
}
