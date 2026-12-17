package com.sandoval.clubbeat.controller;

import com.sandoval.clubbeat.dto.DesasignacionDjResponse;
import com.sandoval.clubbeat.dto.DiscotecaDto;
import com.sandoval.clubbeat.dto.DjAsignacionRequest;
import com.sandoval.clubbeat.dto.DjAsignacionResponse;
import com.sandoval.clubbeat.dto.DjSalaDto;
import com.sandoval.clubbeat.dto.MiembroRequest;
import com.sandoval.clubbeat.dto.MiembroResponse;
import com.sandoval.clubbeat.dto.SalaDto;
import com.sandoval.clubbeat.dto.SalaRequest;
import com.sandoval.clubbeat.dto.SesionResumenDto;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.security.PrincipalClubBeat;
import com.sandoval.clubbeat.service.CatalogoService;
import com.sandoval.clubbeat.service.MembresiaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/discotecas")
@Tag(name = "Catálogo")
public class CatalogoController {

    private final CatalogoService catalogo;
    private final MembresiaService membresias;

    public CatalogoController(CatalogoService catalogo, MembresiaService membresias) {
        this.catalogo = catalogo;
        this.membresias = membresias;
    }

    @GetMapping({"", "/"})
    @Operation(summary = "Discotecas donde el usuario tiene membresía activa; el admin general ve todas.")
    public List<DiscotecaDto> discotecas(@AuthenticationPrincipal PrincipalClubBeat principal) {
        return catalogo.discotecas(idUsuario(principal));
    }

    @GetMapping("/{idDiscoteca}/salas")
    @Operation(summary = "Salas de una discoteca accesible para el usuario.")
    public List<SalaDto> salas(@PathVariable int idDiscoteca,
            @AuthenticationPrincipal PrincipalClubBeat principal) {
        return catalogo.salas(idUsuario(principal), idDiscoteca);
    }

    @PostMapping("/{idDiscoteca}/salas")
    @Operation(summary = "El administrador de la discoteca da de alta una sala.")
    public ResponseEntity<SalaDto> crearSala(@PathVariable int idDiscoteca,
            @RequestBody SalaRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        SalaDto sala = catalogo.crearSala(idUsuario(principal), idDiscoteca, peticion);
        return ResponseEntity
                .created(URI.create("/api/discotecas/" + idDiscoteca + "/salas/" + sala.idSala()))
                .body(sala);
    }

    @GetMapping("/{idDiscoteca}/sesiones")
    @Operation(summary = "Sesiones de una discoteca; el administrador las ve todas.")
    public List<SesionResumenDto> sesiones(@PathVariable int idDiscoteca,
            @AuthenticationPrincipal PrincipalClubBeat principal) {
        return catalogo.sesiones(idUsuario(principal), idDiscoteca);
    }

    @PostMapping("/{idDiscoteca}/miembros")
    @Operation(summary = "Asigna DJ (con salas) o ADMIN_DISCOTECA a un usuario existente.")
    public MiembroResponse asignarMiembro(@PathVariable int idDiscoteca,
            @RequestBody MiembroRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        int idMembresia = membresias.asignarMiembro(
                idUsuario(principal), idDiscoteca, peticion);
        return new MiembroResponse(idMembresia);
    }

    @GetMapping("/{idDiscoteca}/dj-salas")
    @Operation(summary = "Salas de la discoteca con el DJ responsable asignado a cada una.")
    public List<DjSalaDto> djSalas(@PathVariable int idDiscoteca,
            @AuthenticationPrincipal PrincipalClubBeat principal) {
        return membresias.djSalas(idUsuario(principal), idDiscoteca);
    }

    @PostMapping("/{idDiscoteca}/salas/{idSala}/dj")
    @Operation(summary = "Asigna o reasigna el DJ responsable de una sala.")
    public DjAsignacionResponse asignarDjSala(@PathVariable int idDiscoteca,
            @PathVariable int idSala,
            @RequestBody DjAsignacionRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return membresias.asignarDjSala(
                idUsuario(principal), idDiscoteca, idSala, peticion);
    }

    @DeleteMapping("/{idDiscoteca}/salas/{idSala}/dj")
    @Operation(summary = "Quita el DJ responsable de una sala sin borrar el historial.")
    public DesasignacionDjResponse desasignarDjSala(@PathVariable int idDiscoteca,
            @PathVariable int idSala,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return membresias.desasignarDjSala(idUsuario(principal), idDiscoteca, idSala);
    }

    @DeleteMapping("/{idDiscoteca}/salas/{idSala}")
    @Operation(summary = "Desactiva una sala (no se puede si tiene sesiones en curso).")
    public ResponseEntity<Void> eliminarSala(@PathVariable int idDiscoteca,
            @PathVariable int idSala,
            @AuthenticationPrincipal PrincipalClubBeat principal) {
        catalogo.eliminarSala(idUsuario(principal), idDiscoteca, idSala);
        return ResponseEntity.noContent().build();
    }

    private static int idUsuario(PrincipalClubBeat principal) {
        if (principal == null) {
            throw ApiException.noAutorizado("El token no identifica un usuario válido.");
        }
        return principal.idUsuario();
    }
}
