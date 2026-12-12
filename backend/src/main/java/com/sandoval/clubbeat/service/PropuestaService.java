package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.CrearPropuestaRequest;
import com.sandoval.clubbeat.dto.PropuestaCreadaResponse;
import com.sandoval.clubbeat.dto.PropuestaRankingDto;
import com.sandoval.clubbeat.dto.PropuestasResponse;
import com.sandoval.clubbeat.entity.Cancion;
import com.sandoval.clubbeat.entity.ConfiguracionPropuesta;
import com.sandoval.clubbeat.entity.Participacion;
import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.Voto;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.CancionRepository;
import com.sandoval.clubbeat.repository.ConfiguracionPropuestaRepository;
import com.sandoval.clubbeat.repository.ParticipacionRepository;
import com.sandoval.clubbeat.repository.PropuestaRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.repository.VotoRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Propuestas, votos y ranking. Los límites (3 propuestas y 60 s) se leen de
 * {@code configuracion_propuesta}; el cliente nunca los envía. Las decisiones
 * del DJ viven en {@link DecisionService}.
 */
@Service
public class PropuestaService {

    private static final short ID_CONFIGURACION = 1;
    private static final int MAX_POR_DEFECTO = 3;
    private static final int SEGUNDOS_POR_DEFECTO = 60;

    private final SesionMusicalRepository sesiones;
    private final PropuestaRepository propuestas;
    private final ParticipacionRepository participaciones;
    private final CancionRepository canciones;
    private final VotoRepository votos;
    private final ConfiguracionPropuestaRepository configuracion;
    private final SesionAutorizacionService autorizacionSesion;
    private final AutorizacionService autorizacion;
    private final SesionNotifier notificador;

    public PropuestaService(SesionMusicalRepository sesiones, PropuestaRepository propuestas,
            ParticipacionRepository participaciones, CancionRepository canciones,
            VotoRepository votos, ConfiguracionPropuestaRepository configuracion,
            SesionAutorizacionService autorizacionSesion, AutorizacionService autorizacion,
            SesionNotifier notificador) {
        this.sesiones = sesiones;
        this.propuestas = propuestas;
        this.participaciones = participaciones;
        this.canciones = canciones;
        this.votos = votos;
        this.configuracion = configuracion;
        this.autorizacionSesion = autorizacionSesion;
        this.autorizacion = autorizacion;
        this.notificador = notificador;
    }

    @Transactional
    public PropuestaCreadaResponse crear(int idUsuario, int idSesion,
            CrearPropuestaRequest peticion) {
        Integer idCancion = peticion == null ? null : peticion.idCancion();
        if (idCancion == null || idCancion <= 0) {
            throw ApiException.solicitudInvalida(CodigosError.CANCION_INVALIDA,
                    "Debe indicar una canción del catálogo.");
        }

        SesionMusical sesion = bloquearSesion(idSesion);
        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw ApiException.solicitudInvalida(CodigosError.SESION_NO_ACTIVA_PROPUESTA,
                    "La sesión no está activa.");
        }

        Participacion participacion = participacionActiva(idUsuario, idSesion,
                CodigosError.SIN_PARTICIPACION,
                "No participa activamente en esta sesión.");

        Cancion cancion = canciones.findById(idCancion)
                .filter(Cancion::isActiva)
                .orElseThrow(() -> ApiException.solicitudInvalida(
                        CodigosError.CANCION_NO_DISPONIBLE,
                        "La canción no está disponible en el catálogo."));

        if (propuestas.existsByIdSesionAndCancion_IdCancion(idSesion, idCancion)) {
            throw ApiException.conflicto(CodigosError.CANCION_YA_PROPUESTA,
                    "Esa canción ya fue propuesta en esta sesión.");
        }

        ConfiguracionPropuesta limites = configuracion.findById(ID_CONFIGURACION).orElse(null);
        int maximo = limites == null || limites.getMaxPropuestasPorParticipante() == null
                ? MAX_POR_DEFECTO
                : limites.getMaxPropuestasPorParticipante();
        int segundos = limites == null || limites.getSegundosEntrePropuestas() == null
                ? SEGUNDOS_POR_DEFECTO
                : limites.getSegundosEntrePropuestas();

        long cantidad = propuestas.countByIdSesionAndIdParticipacion(
                idSesion, participacion.getIdParticipacion());
        if (cantidad >= maximo) {
            throw ApiException.conflicto(CodigosError.LIMITE_PROPUESTAS,
                    "Ya alcanzó el máximo de propuestas permitidas en esta sesión.");
        }

        Instant ahora = Instant.now();
        if (segundos > 0) {
            Instant ultima = propuestas
                    .findFirstByIdSesionAndIdParticipacionOrderByFechaPropuestaDesc(
                            idSesion, participacion.getIdParticipacion())
                    .map(Propuesta::getFechaPropuesta)
                    .orElse(null);
            if (ultima != null && ultima.plusSeconds(segundos).isAfter(ahora)) {
                throw ApiException.demasiadasSolicitudes(CodigosError.INTERVALO_PROPUESTAS,
                        "Debe esperar antes de proponer otra canción.");
            }
        }

        Propuesta propuesta = new Propuesta();
        propuesta.setIdSesion(idSesion);
        propuesta.setIdParticipacion(participacion.getIdParticipacion());
        propuesta.setCancion(cancion);
        propuesta.setEstado(EstadoPropuesta.PENDIENTE);
        propuesta.setEstadoVotacion(EstadoVotacion.CERRADA);
        propuesta.setFechaPropuesta(ahora);
        propuestas.saveAndFlush(propuesta);

        notificador.propuestaActualizada(idSesion, "propuestaCreada",
                propuesta.getIdPropuesta(), EstadoPropuesta.PENDIENTE.name());

        return new PropuestaCreadaResponse(propuesta.getIdPropuesta(),
                participacion.getIdParticipacion());
    }

    @Transactional(readOnly = true)
    public PropuestasResponse listar(int idUsuario, int idSesion) {
        SesionMusical sesion = sesiones.findById(idSesion)
                .orElseThrow(PropuestaService::propuestaInexistente);

        boolean autorizado = autorizacionSesion.esDjResponsable(idUsuario, sesion)
                || autorizacion.administra(idUsuario, sesion.getIdDiscoteca())
                || autorizacionSesion.tieneParticipacionActiva(idUsuario, idSesion);
        if (!autorizado) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "No tiene acceso a las propuestas de esta sesión.");
        }

        Map<Integer, Integer> conteo = new HashMap<>();
        for (Object[] fila : votos.contarPorPropuesta(idSesion)) {
            conteo.put((Integer) fila[0], ((Number) fila[1]).intValue());
        }

        List<Propuesta> lista = propuestas.listarConCancion(idSesion);

        Map<Integer, Integer> frecuencia = new HashMap<>();
        for (Propuesta propuesta : lista) {
            int total = conteo.getOrDefault(propuesta.getIdPropuesta(), 0);
            frecuencia.merge(total, 1, Integer::sum);
        }

        List<FilaRanking> filas = new ArrayList<>();
        for (Propuesta propuesta : lista) {
            filas.add(new FilaRanking(propuesta,
                    conteo.getOrDefault(propuesta.getIdPropuesta(), 0)));
        }
        filas.sort(Comparator.comparingInt(FilaRanking::votos).reversed()
                .thenComparing(fila -> fila.propuesta().getFechaPropuesta())
                .thenComparing(fila -> fila.propuesta().getIdPropuesta()));

        List<PropuestaRankingDto> ranking = new ArrayList<>(filas.size());
        Integer votosPrevios = null;
        int puesto = 0;
        for (int i = 0; i < filas.size(); i++) {
            FilaRanking fila = filas.get(i);
            if (votosPrevios == null || fila.votos() != votosPrevios) {
                puesto = i + 1;
                votosPrevios = fila.votos();
            }

            Propuesta propuesta = fila.propuesta();
            ranking.add(new PropuestaRankingDto(
                    propuesta.getIdPropuesta(),
                    propuesta.getCancion().getIdCancion(),
                    propuesta.getCancion().getTitulo(),
                    propuesta.getCancion().getArtista(),
                    propuesta.getEstado().name(),
                    propuesta.getEstadoVotacion().name(),
                    fila.votos(),
                    propuesta.getFechaPropuesta(),
                    puesto,
                    frecuencia.getOrDefault(fila.votos(), 0) > 1));
        }

        return new PropuestasResponse(ranking,
                votos.idsVotadosPorUsuario(idSesion, idUsuario));
    }

    @Transactional
    public void votar(int idUsuario, int idSesion, int idPropuesta) {
        Propuesta propuesta = obtenerPropuestaAutorizada(idUsuario, idSesion, idPropuesta);

        SesionMusical sesion = bloquearSesion(idSesion);
        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw ApiException.conflicto(CodigosError.SESION_NO_ACTIVA_DECISION,
                    "La sesión no está activa.");
        }

        Participacion participacion = participacionActiva(idUsuario, idSesion,
                CodigosError.VOTANTE_SIN_PARTICIPACION,
                "No existe participación activa.");

        if (propuesta.getEstado() != EstadoPropuesta.APROBADA
                || propuesta.getEstadoVotacion() != EstadoVotacion.ABIERTA) {
            throw ApiException.conflicto(CodigosError.VOTO_NO_PERMITIDO,
                    "Esta propuesta no admite votos.");
        }
        if (votos.existsByIdPropuestaAndIdParticipacion(
                idPropuesta, participacion.getIdParticipacion())) {
            throw ApiException.conflicto(CodigosError.VOTO_DUPLICADO,
                    "Ya votó por esta propuesta.");
        }

        Voto voto = new Voto();
        voto.setIdSesion(idSesion);
        voto.setIdPropuesta(idPropuesta);
        voto.setIdParticipacion(participacion.getIdParticipacion());
        voto.setFechaVoto(Instant.now());
        votos.saveAndFlush(voto);

        notificador.propuestaActualizada(idSesion, "votoRegistrado", idPropuesta, null);
    }

    /**
     * Carga una propuesta con las mismas reglas de acceso que el legado
     * {@code sp_PropuestaObtener}: DJ responsable, administración o participante
     * activo. Además exige que pertenezca a la sesión de la ruta.
     */
    @Transactional(readOnly = true)
    public Propuesta obtenerPropuestaAutorizada(int idUsuario, int idSesion, int idPropuesta) {
        Propuesta propuesta = propuestas.findById(idPropuesta)
                .orElseThrow(PropuestaService::propuestaInexistente);
        if (propuesta.getIdSesion() != idSesion) {
            throw ApiException.solicitudInvalida(CodigosError.PROPUESTA_OTRA_SESION,
                    "La propuesta no pertenece a esa sesión.");
        }

        SesionMusical sesion = sesiones.findById(idSesion)
                .orElseThrow(PropuestaService::propuestaInexistente);
        boolean autorizado = autorizacionSesion.esDjResponsable(idUsuario, sesion)
                || autorizacion.administra(idUsuario, sesion.getIdDiscoteca())
                || autorizacionSesion.tieneParticipacionActiva(idUsuario, idSesion);
        if (!autorizado) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "No tiene acceso a esta propuesta.");
        }
        return propuesta;
    }

    private SesionMusical bloquearSesion(int idSesion) {
        return sesiones.findByIdForUpdate(idSesion)
                .orElseThrow(PropuestaService::propuestaInexistente);
    }

    private Participacion participacionActiva(int idUsuario, int idSesion, String codigo,
            String mensaje) {
        return participaciones.findBySesion_IdSesionAndUsuario_IdUsuario(idSesion, idUsuario)
                .filter(participacion -> participacion.getEstado() == EstadoParticipacion.ACTIVA)
                .filter(participacion -> participacion.getUsuario().isActivo())
                .orElseThrow(() -> ApiException.prohibido(codigo, mensaje));
    }

    private static ApiException propuestaInexistente() {
        return ApiException.noEncontrado(CodigosError.PROPUESTA_INEXISTENTE,
                "La propuesta o la sesión no existe.");
    }

    private record FilaRanking(Propuesta propuesta, int votos) {
    }
}
