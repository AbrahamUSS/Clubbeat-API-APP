package com.sandoval.clubbeat.controller;

import com.sandoval.clubbeat.dto.LoginRequest;
import com.sandoval.clubbeat.dto.PerfilResponse;
import com.sandoval.clubbeat.dto.RegistroRequest;
import com.sandoval.clubbeat.dto.SesionResponse;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.security.PrincipalClubBeat;
import com.sandoval.clubbeat.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/registro")
    @Operation(summary = "Crea una cuenta y devuelve la sesión iniciada.")
    public ResponseEntity<SesionResponse> registro(@RequestBody RegistroRequest peticion) {
        SesionResponse sesion = authService.registrar(peticion);
        return ResponseEntity.created(URI.create("/api/auth/yo")).body(sesion);
    }

    @PostMapping("/login")
    @Operation(summary = "Valida credenciales y emite un token JWT.")
    public SesionResponse login(@RequestBody LoginRequest peticion) {
        return authService.login(peticion);
    }

    @GetMapping("/yo")
    @Operation(summary = "Devuelve el perfil y las membresías del token actual.")
    public PerfilResponse yo(@AuthenticationPrincipal PrincipalClubBeat principal) {
        if (principal == null) {
            throw ApiException.noAutorizado("El token no identifica un usuario válido.");
        }
        return authService.perfil(principal.idUsuario());
    }
}
