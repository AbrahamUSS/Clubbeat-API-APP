package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.DesasignacionDjResponse;
import com.sandoval.clubbeat.dto.DjAsignacionRequest;
import com.sandoval.clubbeat.dto.DjAsignacionResponse;
import com.sandoval.clubbeat.dto.DjSalaDto;
import com.sandoval.clubbeat.dto.MiembroRequest;
import com.sandoval.clubbeat.dto.SalaDto;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.entity.DjSala;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Sala;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
import com.sandoval.clubbeat.repository.DjSalaRepository;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.SalaRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class MembresiaService {

    private static final List<EstadoSesion> EN_CURSO =
            List.of(EstadoSesion.ACTIVA, EstadoSesion.PAUSADA);

    private final AutorizacionService autorizacion;
    private final UsuarioRepository usuarios;
    private final DiscotecaRepository discotecas;
    private final SalaRepository salas;
    private final MembresiaRepository membresias;
    private final DjSalaRepository djSalas;
    private final SesionMusicalRepository sesiones;

    public MembresiaService(AutorizacionService autorizacion, UsuarioRepository usuarios,
            DiscotecaRepository discotecas, SalaRepository salas,
            MembresiaRepository membresias, DjSalaRepository djSalas,
            SesionMusicalRepository sesiones) {
        this.autorizacion = autorizacion;
        this.usuarios = usuarios;
        this.discotecas = discotecas;
        this.salas = salas;
        this.membresias = membresias;
        this.djSalas = djSalas;
        this.sesiones = sesiones;
    }

    @Transactional
    public int asignarMiembro(int idUsuarioEjecutor, int idDiscoteca, MiembroRequest peticion) {
        if (peticion == null || esBlanco(peticion.correo()) || esBlanco(peticion.rol())) {
            throw ApiException.solicitudInvalida(CodigosError.DATOS_INVALIDOS,
                    "Correo y rol son obligatorios.");
        }

        List<Integer> idsSalas = peticion.idsSalas() == null ? List.of()
                : peticion.idsSalas().stream().filter(Objects::nonNull).distinct().toList();
        if (idsSalas.stream().anyMatch(id -> id <= 0)) {
            throw ApiException.solicitudInvalida(CodigosError.DATOS_INVALIDOS,
                    "Los identificadores de sala no son válidos.");
        }
        if (peticion.rol().trim().equalsIgnoreCase(RolMembresia.DJ.name())
                && idsSalas.isEmpty()) {
            throw ApiException.solicitudInvalida(CodigosError.DJ_SIN_SALAS,
                    "Debe seleccionar al menos una sala para el DJ.");
        }

        autorizacion.exigirAdministra(idUsuarioEjecutor, idDiscoteca);

        RolMembresia rol = parsearRol(peticion.rol());
        String correo = normalizarCorreo(peticion.correo());

        Usuario usuario = usuarios.findByCorreo(correo)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> ApiException.solicitudInvalida(
                        CodigosError.USUARIO_INEXISTENTE, "Usuario inexistente o inactivo."));

        Discoteca discoteca = discotecas.findById(idDiscoteca)
                .orElseThrow(() -> ApiException.noEncontrado(
                        CodigosError.SALA_INEXISTENTE, "La discoteca no existe."));

        List<Sala> salasAsignadas = rol == RolMembresia.DJ
                ? validarSalasDj(idDiscoteca, idsSalas)
                : List.of();

        Membresia membresia = membresias
                .findByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRol(
                        usuario.getIdUsuario(), idDiscoteca, rol)
                .orElseGet(() -> {
                    Membresia nueva = new Membresia();
                    nueva.setUsuario(usuario);
                    nueva.setDiscoteca(discoteca);
                    nueva.setRol(rol);
                    nueva.setFechaAsignacion(Instant.now());
                    return nueva;
                });

        membresia.setActiva(true);
        membresias.saveAndFlush(membresia);

        if (rol == RolMembresia.DJ) {
            sincronizarSalasDj(membresia, idDiscoteca, salasAsignadas);
        }

        return membresia.getIdMembresia();
    }

    @Transactional
    public DjAsignacionResponse asignarDjSala(int idUsuarioEjecutor, int idDiscoteca, int idSala,
            DjAsignacionRequest peticion) {
        if (peticion == null || esBlanco(peticion.correo())) {
            throw ApiException.solicitudInvalida(CodigosError.DATOS_INVALIDOS,
                    "El correo del DJ es obligatorio.");
        }

        autorizacion.exigirAdministra(idUsuarioEjecutor, idDiscoteca);

        Sala sala = salas.findByIdSalaAndDiscoteca_IdDiscoteca(idSala, idDiscoteca)
                .orElseThrow(MembresiaService::salaAjena);
        if (!sala.isActiva()) {
            throw ApiException.solicitudInvalida(CodigosError.SALA_INACTIVA,
                    "La sala está inactiva.");
        }

        String correo = normalizarCorreo(peticion.correo());
        Usuario dj = usuarios.findByCorreo(correo)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> ApiException.solicitudInvalida(
                        CodigosError.USUARIO_INEXISTENTE, "Usuario inexistente o inactivo."));

        Membresia membresiaDj = membresias
                .findFirstByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRolAndActivaTrueOrderByIdMembresiaDesc(
                        dj.getIdUsuario(), idDiscoteca, RolMembresia.DJ)
                .orElseThrow(() -> ApiException.prohibido(
                        CodigosError.NO_ES_DJ, "No es DJ activo de esta discoteca."));

        asignarInterno(membresiaDj, sala);
        return new DjAsignacionResponse(idSala, peticion.correo().trim());
    }

    @Transactional
    public DesasignacionDjResponse desasignarDjSala(int idUsuarioEjecutor, int idDiscoteca,
            int idSala) {
        autorizacion.exigirAdministra(idUsuarioEjecutor, idDiscoteca);

        salas.findByIdSalaAndDiscoteca_IdDiscoteca(idSala, idDiscoteca)
                .orElseThrow(MembresiaService::salaAjena);

        djSalas.findBySala_IdSalaAndActivaTrue(idSala).ifPresent(asignacion -> {
            asignacion.setActiva(false);
            djSalas.saveAndFlush(asignacion);
        });

        return new DesasignacionDjResponse(idSala);
    }

    @Transactional(readOnly = true)
    public List<DjSalaDto> djSalas(int idUsuarioEjecutor, int idDiscoteca) {
        autorizacion.exigirAdministra(idUsuarioEjecutor, idDiscoteca);

        Map<Integer, DjSala> activas = new HashMap<>();
        for (DjSala asignacion : djSalas.findBySala_Discoteca_IdDiscotecaAndActivaTrue(idDiscoteca)) {
            activas.putIfAbsent(asignacion.getSala().getIdSala(), asignacion);
        }

        return salas.findByDiscoteca_IdDiscotecaOrderByNombreAsc(idDiscoteca).stream()
                .map(sala -> mapearDjSala(sala, activas.get(sala.getIdSala())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SalaDto> salasDelDj(int idUsuario) {
        return djSalas.findSalasActivasDelDj(idUsuario, RolMembresia.DJ).stream()
                .map(asignacion -> mapearSala(asignacion.getSala()))
                .toList();
    }

    private void sincronizarSalasDj(Membresia membresia, int idDiscoteca, List<Sala> destino) {
        Set<Integer> idsDestino = destino.stream()
                .map(Sala::getIdSala)
                .collect(Collectors.toSet());

        for (DjSala asignacion : djSalas
                .findByMembresiaDj_IdMembresiaAndActivaTrue(membresia.getIdMembresia())) {
            boolean mismaDiscoteca = Integer.valueOf(idDiscoteca)
                    .equals(asignacion.getSala().getDiscoteca().getIdDiscoteca());
            if (mismaDiscoteca && !idsDestino.contains(asignacion.getSala().getIdSala())) {
                asignacion.setActiva(false);
                djSalas.saveAndFlush(asignacion);
            }
        }

        for (Sala sala : destino) {
            asignarInterno(membresia, sala);
        }
    }

    private void asignarInterno(Membresia membresia, Sala sala) {
        djSalas.findBySala_IdSalaAndActivaTrue(sala.getIdSala())
                .filter(actual -> !actual.getMembresiaDj().getIdMembresia()
                        .equals(membresia.getIdMembresia()))
                .ifPresent(actual -> {
                    actual.setActiva(false);
                    djSalas.saveAndFlush(actual);
                });

        DjSala asignacion = djSalas
                .findBySala_IdSalaAndMembresiaDj_IdMembresia(
                        sala.getIdSala(), membresia.getIdMembresia())
                .orElseGet(() -> {
                    DjSala nueva = new DjSala();
                    nueva.setSala(sala);
                    nueva.setMembresiaDj(membresia);
                    return nueva;
                });

        asignacion.setActiva(true);
        asignacion.setFechaAsignacion(Instant.now());
        djSalas.saveAndFlush(asignacion);
    }

    private List<Sala> validarSalasDj(int idDiscoteca, List<Integer> idsSalas) {
        List<Integer> ids = idsSalas == null ? List.of() : idsSalas.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (ids.isEmpty()) {
            throw ApiException.solicitudInvalida(CodigosError.DJ_SIN_SALAS,
                    "Debe seleccionar al menos una sala para el DJ.");
        }

        List<Sala> encontradas = salas.findAllById(ids);
        if (encontradas.size() != ids.size()) {
            throw salaAjena();
        }
        for (Sala sala : encontradas) {
            if (!Integer.valueOf(idDiscoteca).equals(sala.getDiscoteca().getIdDiscoteca())
                    || !sala.isActiva()) {
                throw salaAjena();
            }
        }
        return encontradas;
    }

    private DjSalaDto mapearDjSala(Sala sala, DjSala asignacion) {
        if (asignacion == null) {
            return new DjSalaDto(sala.getIdSala(), sala.getNombre(), sala.isActiva(),
                    null, null, null, null);
        }

        Membresia membresia = asignacion.getMembresiaDj();
        Usuario usuario = membresia.getUsuario();
        if (membresia.getRol() != RolMembresia.DJ || !membresia.isActiva()
                || !usuario.isActivo()) {
            return new DjSalaDto(sala.getIdSala(), sala.getNombre(), sala.isActiva(),
                    membresia.getIdMembresia(), null, null, null);
        }

        return new DjSalaDto(sala.getIdSala(), sala.getNombre(), sala.isActiva(),
                membresia.getIdMembresia(), usuario.getIdUsuario(), usuario.getNombre(),
                usuario.getCorreo());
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

    private static RolMembresia parsearRol(String rol) {
        try {
            return RolMembresia.valueOf(rol.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw ApiException.solicitudInvalida(CodigosError.ROL_INVALIDO, "Rol no válido.");
        }
    }

    private static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean esBlanco(String valor) {
        return valor == null || valor.isBlank();
    }

    private static ApiException salaAjena() {
        return ApiException.solicitudInvalida(CodigosError.SALA_AJENA,
                "La sala no pertenece a esta discoteca o está inactiva.");
    }
}
