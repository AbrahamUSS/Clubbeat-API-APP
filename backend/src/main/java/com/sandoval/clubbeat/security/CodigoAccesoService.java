package com.sandoval.clubbeat.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Códigos cortos de acceso con HMAC-SHA256 y un secreto del servidor. El código
 * en claro solo se devuelve una vez; en la base queda únicamente el hash.
 * (Réplica de ClubBeat.Api.Security.CodigoAccesoService del legado.)
 */
@Service
public class CodigoAccesoService {

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String ALGORITMO = "HmacSHA256";

    private final byte[] clave;
    private final int minutosVigencia;
    private final int longitudCodigo;
    private final SecureRandom aleatorio = new SecureRandom();

    public CodigoAccesoService(
            @Value("${clubbeat.acceso.clave}") String clave,
            @Value("${clubbeat.acceso.minutos-vigencia:240}") int minutosVigencia,
            @Value("${clubbeat.acceso.longitud-codigo:6}") int longitudCodigo) {

        if (clave == null || clave.length() < 32) {
            throw new IllegalStateException(
                    "clubbeat.acceso.clave debe tener al menos 32 caracteres; use CLUBBEAT_ACCESO_CLAVE.");
        }
        if (minutosVigencia < 5 || minutosVigencia > 10080) {
            throw new IllegalStateException(
                    "clubbeat.acceso.minutos-vigencia debe estar entre 5 y 10080.");
        }
        if (longitudCodigo < 4 || longitudCodigo > 12) {
            throw new IllegalStateException(
                    "clubbeat.acceso.longitud-codigo debe estar entre 4 y 12.");
        }

        this.clave = clave.getBytes(StandardCharsets.UTF_8);
        this.minutosVigencia = minutosVigencia;
        this.longitudCodigo = longitudCodigo;
    }

    /** Código legible, su hash y la expiración; el claro no se puede recuperar. */
    public CodigoGenerado generar() {
        StringBuilder codigo = new StringBuilder(longitudCodigo);
        for (int i = 0; i < longitudCodigo; i++) {
            codigo.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
        }
        String claro = codigo.toString();
        return new CodigoGenerado(claro, hashear(claro),
                Instant.now().plus(minutosVigencia, ChronoUnit.MINUTES));
    }

    /** Normaliza y calcula el hash de un código recibido del cliente. */
    public byte[] hashear(String codigo) {
        try {
            Mac mac = Mac.getInstance(ALGORITMO);
            mac.init(new SecretKeySpec(clave, ALGORITMO));
            return mac.doFinal(normalizar(codigo).getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("No fue posible calcular el código de acceso.", ex);
        }
    }

    public static String normalizar(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return "";
        }
        StringBuilder limpio = new StringBuilder(codigo.length());
        for (char caracter : codigo.toCharArray()) {
            if (!Character.isWhitespace(caracter) && caracter != '-') {
                limpio.append(caracter);
            }
        }
        return limpio.toString().toUpperCase(java.util.Locale.ROOT);
    }

    public record CodigoGenerado(String codigo, byte[] hash, Instant expira) {
    }
}
