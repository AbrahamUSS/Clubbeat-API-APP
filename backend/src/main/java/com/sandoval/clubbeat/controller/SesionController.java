package com.sandoval.clubbeat.controller;

import com.sandoval.clubbeat.dto.CodigoAccesoResponse;
import com.sandoval.clubbeat.dto.CrearSesionRequest;
import com.sandoval.clubbeat.dto.IngresoRequest;
import com.sandoval.clubbeat.dto.IngresoResponse;
import com.sandoval.clubbeat.dto.ParticipanteDto;
import com.sandoval.clubbeat.dto.SesionCreadaResponse;
import com.sandoval.clubbeat.dto.SesionDetalleResponse;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.security.PrincipalClubBeat;
import com.sandoval.clubbeat.service.ParticipacionService;
import com.sandoval.clubbeat.service.SesionService;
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
@RequestMapping("/api/sesiones")
@Tag(name = "Sesiones")
public class SesionController {

    private final SesionService sesiones;
    private final ParticipacionService participaciones;

    public SesionController(SesionService sesiones, ParticipacionService participaciones) {
        this.sesiones = sesiones;
        this.participaciones = participaciones;
    }

    @PostMapping({"", "/"})
    @Operation(summary = "Un DJ activo programa una sesión en una sala de su discoteca.")
    public ResponseEntity<SesionCreadaResponse> crear(@RequestBody CrearSesionRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        SesionCreadaResponse creada = sesiones.crear(idUsuario(principal), peticion);
        return ResponseEntity
                .created(URI.create("/api/sesiones/" + creada.idSesion()))
                .body(creada);
    }

    @GetMapping("/{idSesion}")
    @Operation(summary = "Detalle, contadores y mi participación.")
    public SesionDetalleResponse consultar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return sesiones.consultar(idUsuario(principal), idSesion);
    }

    @PostMapping("/{idSesion}/abrir")
    @Operation(summary = "Activa la sesión y devuelve el código en claro por única vez.")
    public CodigoAccesoResponse abrir(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return sesiones.abrir(idUsuario(principal), idSesion);
    }

    @PostMapping("/{idSesion}/codigo")
    @Operation(summary = "Regenera el código de acceso sin cerrar la sesión.")
    public CodigoAccesoResponse regenerarCodigo(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return sesiones.regenerarCodigo(idUsuario(principal), idSesion);
    }

    @PostMapping("/{idSesion}/pausar")
    @Operation(summary = "Pausa una sesión activa.")
    public ResponseEntity<Void> pausar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        sesiones.pausar(idUsuario(principal), idSesion);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idSesion}/reanudar")
    @Operation(summary = "Reanuda una sesión pausada si el código sigue vigente.")
    public ResponseEntity<Void> reanudar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        sesiones.reanudar(idUsuario(principal), idSesion);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idSesion}/cerrar")
    @Operation(summary = "Cierra la sesión y resuelve propuestas, cola, desempate y participaciones.")
    public ResponseEntity<Void> cerrar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        sesiones.cerrar(idUsuario(principal), idSesion);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idSesion}/cancelar")
    @Operation(summary = "Cancela una sesión programada.")
    public ResponseEntity<Void> cancelar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        sesiones.cancelar(idUsuario(principal), idSesion);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{idSesion}/liberar")
    @Operation(summary = "El administrador libera una sesión abandonada y limpia sus datos abiertos.")
    public ResponseEntity<Void> liberar(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        sesiones.liberar(idUsuario(principal), idSesion);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/ingresar")
    @Operation(summary = "Canjea el código de acceso y crea o reactiva la participación.")
    public IngresoResponse ingresar(@RequestBody IngresoRequest peticion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return participaciones.ingresar(idUsuario(principal), peticion);
    }

    @DeleteMapping("/{idSesion}/participacion")
    @Operation(summary = "El asistente sale de la sesión.")
    public ResponseEntity<Void> salir(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        participaciones.salir(idUsuario(principal), idSesion);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{idSesion}/participantes")
    @Operation(summary = "Lista los participantes de la sesión.")
    public List<ParticipanteDto> participantes(@PathVariable int idSesion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        return participaciones.participantes(idUsuario(principal), idSesion);
    }

    @PostMapping("/{idSesion}/participantes/{idParticipacion}/bloquear")
    @Operation(summary = "El DJ responsable bloquea a un participante.")
    public ResponseEntity<Void> bloquear(@PathVariable int idSesion,
            @PathVariable int idParticipacion,
            @AuthenticationPrincipal PrincipalClubBeat principal) {

        participaciones.bloquear(idUsuario(principal), idSesion, idParticipacion);
        return ResponseEntity.noContent().build();
    }

    private static int idUsuario(PrincipalClubBeat principal) {
        if (principal == null) {
            throw ApiException.noAutorizado("El token no identifica un usuario válido.");
        }
        return principal.idUsuario();
    }
}
