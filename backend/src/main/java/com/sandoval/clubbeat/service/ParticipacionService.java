package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.IngresoRequest;
import com.sandoval.clubbeat.dto.IngresoResponse;
import com.sandoval.clubbeat.dto.ParticipanteDto;
import com.sandoval.clubbeat.entity.Participacion;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.ParticipacionRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import com.sandoval.clubbeat.security.CodigoAccesoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Ingreso por código, salida y control de participantes. El canje se serializa
 * con el bloqueo de la sesión; la participación se bloquea además para que dos
 * intentos simultáneos del mismo usuario no dupliquen filas.
 */
@Service
public class ParticipacionService {

    private final SesionMusicalRepository sesiones;
    private final UsuarioRepository usuarios;
    private final ParticipacionRepository participaciones;
    private final CodigoAccesoService codigos;
    private final SesionAutorizacionService autorizacionSesion;
    private final AutorizacionService autorizacion;
    private final SesionNotifier notificador;

    public ParticipacionService(SesionMusicalRepository sesiones, UsuarioRepository usuarios,
            ParticipacionRepository participaciones, CodigoAccesoService codigos,
            SesionAutorizacionService autorizacionSesion, AutorizacionService autorizacion,
            SesionNotifier notificador) {
        this.sesiones = sesiones;
        this.usuarios = usuarios;
        this.participaciones = participaciones;
        this.codigos = codigos;
        this.autorizacionSesion = autorizacionSesion;
        this.autorizacion = autorizacion;
        this.notificador = notificador;
    }

    /**
     * Idempotente: si ya participa devuelve la misma participación; desde
     * RETIRADA se reactiva actualizando la fecha de ingreso.
     */
    @Transactional
    public IngresoResponse ingresar(int idUsuario, IngresoRequest peticion) {
        String codigo = peticion == null ? null : peticion.codigo();
        if (codigo == null || codigo.isBlank()) {
            throw ApiException.solicitudInvalida(CodigosError.CODIGO_REQUERIDO,
                    "El código de acceso es obligatorio.");
        }

        SesionMusical sesion = sesiones
                .buscarPorCodigoVigente(codigos.hashear(codigo), Instant.now())
                .orElseThrow(() -> ApiException.solicitudInvalida(CodigosError.CODIGO_INVALIDO,
                        "El código no es válido o ya caducó."));

        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw ApiException.solicitudInvalida(CodigosError.SESION_NO_ACTIVA,
                    "La sesión no está activa en este momento.");
        }

        Usuario usuario = usuarios.findById(idUsuario)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> ApiException.solicitudInvalida(CodigosError.USUARIO_INEXISTENTE,
                        "Usuario inexistente o inactivo."));

        Participacion participacion = participaciones
                .buscarParaActualizar(sesion.getIdSesion(), idUsuario)
                .orElse(null);

        boolean reingreso = false;
        if (participacion == null) {
            participacion = new Participacion();
            participacion.setSesion(sesion);
            participacion.setUsuario(usuario);
            participacion.setEstado(EstadoParticipacion.ACTIVA);
            participacion.setFechaIngreso(Instant.now());
            participaciones.saveAndFlush(participacion);
        } else if (participacion.getEstado() == EstadoParticipacion.BLOQUEADA) {
            throw ApiException.prohibido(CodigosError.PARTICIPANTE_BLOQUEADO,
                    "Su acceso a esta sesión está bloqueado.");
        } else if (participacion.getEstado() == EstadoParticipacion.RETIRADA) {
            participacion.setEstado(EstadoParticipacion.ACTIVA);
            participacion.setFechaIngreso(Instant.now());
            participacion.setFechaSalida(null);
            participaciones.saveAndFlush(participacion);
            reingreso = true;
        }

        notificador.participacionCambiada(sesion.getIdSesion(), "ingreso",
                participacion.getIdParticipacion(), idUsuario);

        return new IngresoResponse(sesion.getIdSesion(), sesion.getNombre(),
                participacion.getIdParticipacion(), reingreso);
    }

    @Transactional
    public void salir(int idUsuario, int idSesion) {
        Participacion participacion = participaciones
                .buscarParaActualizar(idSesion, idUsuario)
                .filter(actual -> actual.getEstado() == EstadoParticipacion.ACTIVA)
                .orElseThrow(() -> ApiException.solicitudInvalida(
                        CodigosError.PARTICIPACION_INEXISTENTE,
                        "No tiene una participación activa en esta sesión."));

        participacion.setEstado(EstadoParticipacion.RETIRADA);
        participacion.setFechaSalida(Instant.now());
        participaciones.saveAndFlush(participacion);

        notificador.participacionCambiada(idSesion, "salida",
                participacion.getIdParticipacion(), idUsuario);
    }

    @Transactional(readOnly = true)
    public List<ParticipanteDto> participantes(int idUsuario, int idSesion) {
        SesionMusical sesion = sesiones.findById(idSesion)
                .orElseThrow(ParticipacionService::sesionInexistente);

        boolean autorizado = autorizacionSesion.esDjResponsable(idUsuario, sesion)
                || autorizacion.administra(idUsuario, sesion.getIdDiscoteca())
                || autorizacionSesion.tieneParticipacionActiva(idUsuario, idSesion);
        if (!autorizado) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "No tiene acceso a la lista de participantes.");
        }

        return participaciones.listarConUsuario(idSesion).stream()
                .map(participacion -> new ParticipanteDto(
                        participacion.getIdParticipacion(),
                        participacion.getUsuario().getIdUsuario(),
                        participacion.getUsuario().getNombre(),
                        participacion.getEstado().name(),
                        participacion.getFechaIngreso(),
                        participacion.getFechaSalida()))
                .toList();
    }

    @Transactional
    public void bloquear(int idUsuario, int idSesion, int idParticipacion) {
        // Si la sesión no existe, el DJ no puede ser responsable: 52021.
        SesionMusical sesion = sesiones.findById(idSesion).orElse(null);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede bloquear participantes.");

        Participacion participacion = participaciones
                .buscarPorIdParaActualizar(idParticipacion, idSesion)
                .orElseThrow(() -> ApiException.solicitudInvalida(
                        CodigosError.PARTICIPACION_INEXISTENTE,
                        "La participación no existe en esta sesión."));

        if (participacion.getEstado() != EstadoParticipacion.BLOQUEADA) {
            participacion.setEstado(EstadoParticipacion.BLOQUEADA);
            participacion.setFechaSalida(Instant.now());
            participaciones.saveAndFlush(participacion);
        }

        notificador.participacionCambiada(idSesion, "bloqueo", idParticipacion,
                participacion.getUsuario().getIdUsuario());
    }

    private static ApiException sesionInexistente() {
        return ApiException.noEncontrado(CodigosError.SESION_INEXISTENTE,
                "La sesión no existe.");
    }
}
