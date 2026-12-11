package com.sandoval.clubbeat.controller;

import com.sandoval.clubbeat.dto.SalaDto;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.security.PrincipalClubBeat;
import com.sandoval.clubbeat.service.MembresiaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dj")
@Tag(name = "DJ")
public class DjController {

    private final MembresiaService membresias;

    public DjController(MembresiaService membresias) {
        this.membresias = membresias;
    }

    @GetMapping("/salas")
    @Operation(summary = "Salas asignadas al DJ autenticado donde puede programar sesiones.")
    public List<SalaDto> salas(@AuthenticationPrincipal PrincipalClubBeat principal) {
        if (principal == null) {
            throw ApiException.noAutorizado("El token no identifica un usuario válido.");
        }
        return membresias.salasDelDj(principal.idUsuario());
    }
}
