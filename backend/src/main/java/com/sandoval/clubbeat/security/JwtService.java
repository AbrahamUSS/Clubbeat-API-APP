package com.sandoval.clubbeat.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.sandoval.clubbeat.dto.MembresiaDto;
import com.sandoval.clubbeat.entity.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtEncoder codificador;
    private final JwtDecoder decodificador;
    private final String emisor;
    private final String audiencia;
    private final long minutosVigencia;

    public JwtService(
            @Value("${clubbeat.jwt.secreto}") String secreto,
            @Value("${clubbeat.jwt.emisor:ClubBeat.Api}") String emisor,
            @Value("${clubbeat.jwt.audiencia:ClubBeat.App}") String audiencia,
            @Value("${clubbeat.jwt.minutos-vigencia:480}") long minutosVigencia) {

        if (secreto == null || secreto.length() < 32) {
            throw new IllegalStateException(
                    "clubbeat.jwt.secreto debe tener al menos 32 caracteres; use CLUBBEAT_JWT_SECRET.");
        }
        if (emisor == null || emisor.isBlank() || audiencia == null || audiencia.isBlank()) {
            throw new IllegalStateException("clubbeat.jwt.emisor y clubbeat.jwt.audiencia son obligatorios.");
        }
        if (minutosVigencia < 5 || minutosVigencia > 43200) {
            throw new IllegalStateException("clubbeat.jwt.minutos-vigencia debe estar entre 5 y 43200.");
        }

        this.emisor = emisor;
        this.audiencia = audiencia;
        this.minutosVigencia = minutosVigencia;

        SecretKey clave = new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.codificador = new NimbusJwtEncoder(new ImmutableSecret<>(clave));

        NimbusJwtDecoder decodificadorNimbus = NimbusJwtDecoder.withSecretKey(clave)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decodificadorNimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ofSeconds(30)),
                new JwtIssuerValidator(emisor),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                        valores -> valores != null && valores.contains(audiencia))));
        this.decodificador = decodificadorNimbus;
    }

    public TokenJwt crear(Usuario usuario, List<MembresiaDto> membresias) {
        return crearConExpiracion(usuario, membresias,
                Instant.now().plus(minutosVigencia, ChronoUnit.MINUTES));
    }

    public TokenJwt crearConExpiracion(Usuario usuario, List<MembresiaDto> membresias,
            Instant expira) {
        Instant ahora = Instant.now();
        Instant emitido = expira.isAfter(ahora) ? ahora : expira.minusSeconds(60);

        List<String> reclamosMembresia = membresias.stream()
                .map(m -> ClubBeatClaims.formatearMembresia(
                        m.idDiscoteca(), m.rol(), m.idMembresia()))
                .toList();

        JwtClaimsSet reclamos = JwtClaimsSet.builder()
                .issuer(emisor)
                .audience(List.of(audiencia))
                .subject(Integer.toString(usuario.getIdUsuario()))
                .issuedAt(emitido)
                .expiresAt(expira)
                .id(UUID.randomUUID().toString().replace("-", ""))
                .claim(ClubBeatClaims.NOMBRE, usuario.getNombre())
                .claim(ClubBeatClaims.CORREO, usuario.getCorreo())
                .claim(ClubBeatClaims.ADMINISTRADOR_GENERAL, usuario.isEsAdministradorGeneral())
                .claim(ClubBeatClaims.MEMBRESIA, reclamosMembresia)
                .build();

        Jwt jwt = codificador.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), reclamos));

        return new TokenJwt(jwt.getTokenValue(), expira);
    }

    public PrincipalClubBeat validar(String token) {
        Jwt jwt = decodificador.decode(token);

        int idUsuario;
        try {
            idUsuario = Integer.parseInt(jwt.getSubject());
        } catch (RuntimeException ex) {
            throw new JwtException("El token no identifica un usuario válido.");
        }
        if (idUsuario <= 0) {
            throw new JwtException("El token no identifica un usuario válido.");
        }

        List<MembresiaToken> membresias = new ArrayList<>();
        List<String> crudas = jwt.getClaimAsStringList(ClubBeatClaims.MEMBRESIA);
        if (crudas != null) {
            for (String cruda : crudas) {
                MembresiaToken membresia = parsearMembresia(cruda);
                if (membresia != null) {
                    membresias.add(membresia);
                }
            }
        }

        String nombre = jwt.getClaimAsString(ClubBeatClaims.NOMBRE);
        String correo = jwt.getClaimAsString(ClubBeatClaims.CORREO);
        Object adminCrudo = jwt.getClaim(ClubBeatClaims.ADMINISTRADOR_GENERAL);
        boolean administradorGeneral = adminCrudo instanceof Boolean valor && valor;

        return new PrincipalClubBeat(idUsuario, nombre, correo, administradorGeneral,
                List.copyOf(membresias));
    }

    private static MembresiaToken parsearMembresia(String cruda) {
        if (cruda == null) {
            return null;
        }
        String[] partes = cruda.split("\\|", -1);
        if (partes.length != 3) {
            return null;
        }
        try {
            return new MembresiaToken(
                    Integer.parseInt(partes[0]), partes[1], Integer.parseInt(partes[2]));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public record TokenJwt(String token, Instant expira) {
    }
}
