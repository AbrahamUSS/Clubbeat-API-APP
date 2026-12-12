package com.sandoval.clubbeat.exception;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con código estable. El manejador global lo traduce a ProblemDetails.
 */
public class ApiException extends RuntimeException {

    private final String codigo;
    private final HttpStatus estado;

    public ApiException(String codigo, String mensaje, HttpStatus estado) {
        super(mensaje);
        this.codigo = codigo;
        this.estado = estado;
    }

    public String getCodigo() {
        return codigo;
    }

    public HttpStatus getEstado() {
        return estado;
    }

    public static ApiException conflicto(String codigo, String mensaje) {
        return new ApiException(codigo, mensaje, HttpStatus.CONFLICT);
    }

    public static ApiException noAutorizado(String mensaje) {
        return new ApiException("no_autorizado", mensaje, HttpStatus.UNAUTHORIZED);
    }

    public static ApiException prohibido(String mensaje) {
        return prohibido("prohibido", mensaje);
    }

    public static ApiException prohibido(String codigo, String mensaje) {
        return new ApiException(codigo, mensaje, HttpStatus.FORBIDDEN);
    }

    public static ApiException noEncontrado(String codigo, String mensaje) {
        return new ApiException(codigo, mensaje, HttpStatus.NOT_FOUND);
    }

    public static ApiException solicitudInvalida(String codigo, String mensaje) {
        return new ApiException(codigo, mensaje, HttpStatus.BAD_REQUEST);
    }

    public static ApiException demasiadasSolicitudes(String codigo, String mensaje) {
        return new ApiException(codigo, mensaje, HttpStatus.TOO_MANY_REQUESTS);
    }
}
