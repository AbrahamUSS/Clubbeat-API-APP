package com.sandoval.clubbeat.controller;

import com.sandoval.clubbeat.dto.CrearPropuestaRequest;
import com.sandoval.clubbeat.dto.DecisionHistorialDto;
import com.sandoval.clubbeat.dto.DecisionRequest;
import com.sandoval.clubbeat.dto.DecisionResponse;
import com.sandoval.clubbeat.dto.PropuestaCreadaResponse;
import com.sandoval.clubbeat.dto.PropuestasResponse;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.security.PrincipalClubBeat;
import com.sandoval.clubbeat.service.DecisionService;
import com.sandoval.clubbeat.service.PropuestaService;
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

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/sesiones")
@Tag(name = "Propuestas")
public class PropuestaController {

    private final PropuestaService propuestas;
    private final DecisionService decisiones;

    public PropuestaController(PropuestaService propuestas, DecisionService decisiones) {
        this.propuestas = propuestas;
        this.decisiones = decisiones;
    }

    @PostMapping("/{idSesion}/propuestas")
    @Operation(summary = "Un participante activo propone una canción (máximo 3 y una cada 60 s).")
    public ResponseEntity<PropuestaCreadaResponse> crear(@PathVariable int idSesion,
            @RequestBody CrearPropuestaRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        PropuestaCreadaResponse creada = propuestas.crear(idUsuario(principal), idSesion, peticion);
        return ResponseEntity
                .created(URI.create("/api/sesiones/" + idSesion + "/propuestas/"
                        + creada.idPropuesta()))
                .body(creada);
    }

    @GetMapping("/{idSesion}/propuestas")
    @Operation(summary = "Ranking de propuestas con votos, puesto, marca de empate y mis votos.")
    public PropuestasResponse listar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return propuestas.listar(idUsuario(principal), idSesion);
    }

    @PostMapping("/{idSesion}/propuestas/{idPropuesta}/votos")
    @Operation(summary = "Vota una propuesta aprobada y con votación abierta (un voto por participante).")
    public ResponseEntity<Void> votar(@PathVariable int idSesion,
            @PathVariable int idPropuesta,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        propuestas.votar(idUsuario(principal), idSesion, idPropuesta);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idSesion}/propuestas/{idPropuesta}/decision")
    @Operation(summary = "El DJ responsable aprueba, pospone, rechaza, encola, inicia, finaliza, omite o retira.")
    public DecisionResponse decidir(@PathVariable int idSesion,
            @PathVariable int idPropuesta,
            @RequestBody(required = false) DecisionRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return decisiones.decidir(idUsuario(principal), idSesion, idPropuesta, peticion);
    }

    @GetMapping("/{idSesion}/decisiones")
    @Operation(summary = "Auditoría de decisiones del DJ (solo DJ responsable o administración).")
    public List<DecisionHistorialDto> historial(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return decisiones.historial(idUsuario(principal), idSesion);
    }

    private static int idUsuario(PrincipalClubBeat principal) {
        if (principal == null) {
            throw ApiException.noAutorizado("El token no identifica un usuario válido.");
        }
        return principal.idUsuario();
    }
}
