package com.sandoval.clubbeat.controller;

import com.sandoval.clubbeat.dto.CancionCreadaResponse;
import com.sandoval.clubbeat.dto.CancionDto;
import com.sandoval.clubbeat.dto.CrearCancionRequest;
import com.sandoval.clubbeat.service.CancionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/canciones")
@Tag(name = "Canciones")
public class CancionController {

    private final CancionService canciones;

    public CancionController(CancionService canciones) {
        this.canciones = canciones;
    }

    @GetMapping({"", "/"})
    @Operation(summary = "Busca canciones por título o artista (máximo 100 resultados).")
    public List<CancionDto> buscar(@RequestParam(required = false) String texto,
            @RequestParam(required = false) Integer limite) {
        return canciones.buscar(texto, limite);
    }

    @PostMapping({"", "/"})
    @Operation(summary = "Crea una canción o devuelve la existente si título, artista y versión coinciden.")
    public ResponseEntity<CancionCreadaResponse> crear(@RequestBody CrearCancionRequest peticion) {
        CancionCreadaResponse creada = canciones.crear(peticion);
        if (!creada.esNueva()) {
            return ResponseEntity.ok(creada);
        }
        return ResponseEntity
                .created(URI.create("/api/canciones/" + creada.idCancion()))
                .body(creada);
    }
}
