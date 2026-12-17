package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.DiscotecaDto;
import com.sandoval.clubbeat.dto.SalaDto;
import com.sandoval.clubbeat.dto.SalaRequest;
import com.sandoval.clubbeat.dto.SesionResumenDto;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.entity.DjSala;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Sala;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
import com.sandoval.clubbeat.repository.DjSalaRepository;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.SalaRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CatalogoService {

    private static final List<EstadoSesion> EN_CURSO =
            List.of(EstadoSesion.ACTIVA, EstadoSesion.PAUSADA);

    private final DiscotecaRepository discotecas;
    private final SalaRepository salas;
    private final SesionMusicalRepository sesiones;
    private final MembresiaRepository membresias;
    private final DjSalaRepository djSalas;
    private final AutorizacionService autorizacion;

    public CatalogoService(DiscotecaRepository discotecas, SalaRepository salas,
            SesionMusicalRepository sesiones, MembresiaRepository membresias,
            DjSalaRepository djSalas, AutorizacionService autorizacion) {
        this.discotecas = discotecas;
        this.salas = salas;
        this.sesiones = sesiones;
        this.membresias = membresias;
        this.djSalas = djSalas;
        this.autorizacion = autorizacion;
    }

    @Transactional(readOnly = true)
    public List<DiscotecaDto> discotecas(int idUsuario) {
        List<Membresia> misMembresias = membresias.findByUsuario_IdUsuarioAndActivaTrue(idUsuario);

        Map<Integer, RolMembresia> roles = new HashMap<>();
        for (Membresia membresia : misMembresias) {
            if (!membresia.getDiscoteca().isActiva()) {
                continue;
            }
            roles.merge(membresia.getDiscoteca().getIdDiscoteca(), membresia.getRol(),
                    (actual, nuevo) -> actual == RolMembresia.ADMIN_DISCOTECA ? actual : nuevo);
        }

        List<Discoteca> visibles;
        if (autorizacion.esAdministradorGeneral(idUsuario)) {
            visibles = discotecas.findByActivaTrueOrderByNombreAsc();
        } else {
            Map<Integer, Discoteca> propias = new LinkedHashMap<>();
            for (Membresia membresia : misMembresias) {
                if (membresia.getDiscoteca().isActiva()) {
                    propias.putIfAbsent(
                            membresia.getDiscoteca().getIdDiscoteca(), membresia.getDiscoteca());
                }
            }
            visibles = propias.values().stream()
                    .sorted(Comparator.comparing(Discoteca::getNombre))
                    .toList();
        }

        return visibles.stream()
                .map(discoteca -> {
                    RolMembresia rol = roles.get(discoteca.getIdDiscoteca());
                    return new DiscotecaDto(
                            discoteca.getIdDiscoteca(),
                            discoteca.getNombre(),
                            discoteca.getDireccion(),
                            rol == null ? null : rol.name());
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SalaDto> salas(int idUsuario, int idDiscoteca) {
        autorizacion.exigirAcceso(idUsuario, idDiscoteca);
        return salas.findByDiscoteca_IdDiscotecaOrderByNombreAsc(idDiscoteca).stream()
                .map(this::mapearSala)
                .toList();
    }

    @Transactional
    public SalaDto crearSala(int idUsuario, int idDiscoteca, SalaRequest peticion) {
        if (peticion == null || peticion.nombre() == null || peticion.nombre().isBlank()) {
            throw ApiException.solicitudInvalida(CodigosError.DATOS_INVALIDOS,
                    "El nombre de la sala es obligatorio.");
        }

        autorizacion.exigirAdministra(idUsuario, idDiscoteca);

        String nombre = peticion.nombre().trim();
        if (nombre.length() > 100) {
            throw ApiException.solicitudInvalida(CodigosError.SALA_INVALIDA,
                    "El nombre de la sala debe tener entre 1 y 100 caracteres.");
        }

        String descripcion = peticion.descripcion() == null ? null : peticion.descripcion().trim();
        if (descripcion != null && descripcion.isEmpty()) {
            descripcion = null;
        }
        if (descripcion != null && descripcion.length() > 500) {
            throw ApiException.solicitudInvalida(CodigosError.SALA_INVALIDA,
                    "La descripción no puede superar los 500 caracteres.");
        }

        Discoteca discoteca = discotecas.findById(idDiscoteca)
                .orElseThrow(() -> ApiException.noEncontrado(CodigosError.SALA_INEXISTENTE,
                        "La discoteca no existe."));

        if (salas.existsByDiscoteca_IdDiscotecaAndNombreIgnoreCase(idDiscoteca, nombre)) {
            throw salaDuplicada();
        }

        Sala sala = new Sala();
        sala.setDiscoteca(discoteca);
        sala.setNombre(nombre);
        sala.setDescripcion(descripcion);
        sala.setActiva(true);

        try {
            salas.saveAndFlush(sala);
        } catch (DataIntegrityViolationException ex) {
            throw salaDuplicada();
        }

        return mapearSala(sala);
    }

    @Transactional(readOnly = true)
    public List<SesionResumenDto> sesiones(int idUsuario, int idDiscoteca) {
        autorizacion.exigirAcceso(idUsuario, idDiscoteca);

        Map<Integer, String> nombresSalas = new HashMap<>();
        for (Sala sala : salas.findByDiscoteca_IdDiscotecaOrderByNombreAsc(idDiscoteca)) {
            nombresSalas.put(sala.getIdSala(), sala.getNombre());
        }

        Instant ahora = Instant.now();
        return sesiones.findByIdDiscotecaOrderByInicioProgramadoDescIdSesionDesc(idDiscoteca)
                .stream()
                .map(sesion -> new SesionResumenDto(
                        sesion.getIdSesion(),
                        sesion.getNombre(),
                        sesion.getEstado().name(),
                        sesion.getIdSala(),
                        nombresSalas.getOrDefault(sesion.getIdSala(), ""),
                        sesion.getInicioProgramado(),
                        sesion.getFechaInicioReal(),
                        sesion.getFechaFinReal(),
                        sesion.getExpiracionCodigoAcceso() != null
                                && sesion.getExpiracionCodigoAcceso().isAfter(ahora)))
                .toList();
    }

    @Transactional
    public void eliminarSala(int idUsuario, int idDiscoteca, int idSala) {
        autorizacion.exigirAdministra(idUsuario, idDiscoteca);
        Sala sala = salas.findByIdSalaAndDiscoteca_IdDiscoteca(idSala, idDiscoteca)
                .orElseThrow(() -> ApiException.noEncontrado(CodigosError.SALA_INEXISTENTE,
                        "La sala no existe."));
        if (sesiones.countByIdSalaAndEstadoIn(idSala, EN_CURSO) > 0) {
            throw ApiException.solicitudInvalida(CodigosError.SALA_INVALIDA,
                    "No se puede eliminar una sala con sesiones en curso.");
        }
        djSalas.findBySala_IdSalaAndActivaTrue(idSala).ifPresent(asignacion -> {
            asignacion.setActiva(false);
            djSalas.save(asignacion);
        });
        sala.setActiva(false);
        salas.save(sala);
    }

    private SalaDto mapearSala(Sala sala) {
        long enCurso = sesiones.countByIdSalaAndEstadoIn(sala.getIdSala(), EN_CURSO);
        return new SalaDto(
                sala.getIdSala(),
                sala.getDiscoteca().getIdDiscoteca(),
                sala.getNombre(),
                sala.getDescripcion(),
                sala.isActiva(),
                (int) enCurso);
    }

    private static ApiException salaDuplicada() {
        return ApiException.conflicto(CodigosError.SALA_DUPLICADA,
                "Ya existe una sala con ese nombre en la discoteca.");
    }
}
