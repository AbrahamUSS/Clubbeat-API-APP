package com.sandoval.clubbeat.controller;

import com.sandoval.clubbeat.dto.AbrirDesempateRequest;
import com.sandoval.clubbeat.dto.DesempateAbiertoResponse;
import com.sandoval.clubbeat.dto.DesempateConsultadoResponse;
import com.sandoval.clubbeat.dto.DesempateResultadoDto;
import com.sandoval.clubbeat.dto.DesempateVotoRequest;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.security.PrincipalClubBeat;
import com.sandoval.clubbeat.service.DesempateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sesiones/{idSesion}/desempate")
@Tag(name = "Desempate")
public class DesempateController {

    private final DesempateService desempates;

    public DesempateController(DesempateService desempates) {
        this.desempates = desempates;
    }

    @PostMapping({"", "/"})
    @Operation(summary = "El DJ abre la votación de desempate; sin cuerpo detecta el empate más alto.")
    public DesempateAbiertoResponse abrir(@PathVariable int idSesion,
            @RequestBody(required = false) AbrirDesempateRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return desempates.abrir(idUsuario(principal), idSesion, peticion);
    }

    @GetMapping({"", "/"})
    @Operation(summary = "Última ronda de desempate (abierta o cerrada) con votos y mi voto.")
    public DesempateConsultadoResponse consultar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return desempates.consultar(idUsuario(principal), idSesion);
    }

    @PostMapping("/{idRonda}/votos")
    @Operation(summary = "Un participante activo vota una candidata (un voto por ronda).")
    public ResponseEntity<Void> votar(@PathVariable int idSesion,
            @PathVariable int idRonda,
            @RequestBody DesempateVotoRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        if (peticion == null || peticion.idPropuesta() == null) {
            throw ApiException.solicitudInvalida(
                    com.sandoval.clubbeat.exception.CodigosError.DESEMPATE_CANDIDATA_INVALIDA,
                    "Debe indicar la propuesta candidata.");
        }
        desempates.votar(idUsuario(principal), idSesion, idRonda, peticion.idPropuesta());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idRonda}/cerrar")
    @Operation(summary = "El DJ cierra la ronda y obtiene la ganadora (si persiste el empate, la más antigua).")
    public List<DesempateResultadoDto> cerrar(@PathVariable int idSesion,
            @PathVariable int idRonda,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return desempates.cerrar(idUsuario(principal), idSesion, idRonda);
    }

    private static int idUsuario(PrincipalClubBeat principal) {
        if (principal == null) {
            throw ApiException.noAutorizado("El token no identifica un usuario válido.");
        }
        return principal.idUsuario();
    }
}
