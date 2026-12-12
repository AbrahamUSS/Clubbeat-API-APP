package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.DecisionHistorialDto;
import com.sandoval.clubbeat.dto.DecisionRequest;
import com.sandoval.clubbeat.dto.DecisionResponse;
import com.sandoval.clubbeat.entity.ColaMusical;
import com.sandoval.clubbeat.entity.HistorialDecisionDj;
import com.sandoval.clubbeat.entity.HistorialReproduccion;
import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.enums.AccionDecision;
import com.sandoval.clubbeat.entity.enums.EstadoCola;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import com.sandoval.clubbeat.entity.enums.ResultadoReproduccion;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.ColaMusicalRepository;
import com.sandoval.clubbeat.repository.HistorialDecisionDjRepository;
import com.sandoval.clubbeat.repository.HistorialReproduccionRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * Decisiones del DJ responsable y auditoría. Reproduce exactamente las
 * transiciones de {@code sp_GestionarPropuestaDJ}: la cola se construye con
 * {@code ENCOLAR} y una sola canción puede estar {@code REPRODUCIENDO}.
 */
@Service
public class DecisionService {

    private static final Set<AccionDecision> EXIGEN_MOTIVO = Set.of(
            AccionDecision.POSPONER, AccionDecision.RECHAZAR, AccionDecision.OMITIR);

    private static final Set<AccionDecision> EXIGEN_CANCION_ACTIVA = Set.of(
            AccionDecision.APROBAR, AccionDecision.ENCOLAR, AccionDecision.INICIAR);

    private final SesionMusicalRepository sesiones;
    private final ColaMusicalRepository cola;
    private final HistorialDecisionDjRepository historialDecisiones;
    private final HistorialReproduccionRepository historialReproduccion;
    private final PropuestaService propuestas;
    private final SesionAutorizacionService autorizacionSesion;
    private final AutorizacionService autorizacion;
    private final SesionNotifier notificador;

    public DecisionService(SesionMusicalRepository sesiones, ColaMusicalRepository cola,
            HistorialDecisionDjRepository historialDecisiones,
            HistorialReproduccionRepository historialReproduccion, PropuestaService propuestas,
            SesionAutorizacionService autorizacionSesion, AutorizacionService autorizacion,
            SesionNotifier notificador) {
        this.sesiones = sesiones;
        this.cola = cola;
        this.historialDecisiones = historialDecisiones;
        this.historialReproduccion = historialReproduccion;
        this.propuestas = propuestas;
        this.autorizacionSesion = autorizacionSesion;
        this.autorizacion = autorizacion;
        this.notificador = notificador;
    }

    @Transactional
    public DecisionResponse decidir(int idUsuario, int idSesion, int idPropuesta,
            DecisionRequest peticion) {
        AccionDecision accion = accionDe(peticion);
        String motivo = motivoDe(peticion, accion);

        Propuesta propuesta = propuestas.obtenerPropuestaAutorizada(idUsuario, idSesion, idPropuesta);

        SesionMusical sesion = sesiones.findByIdForUpdate(idSesion)
                .orElseThrow(DecisionService::propuestaInexistente);
        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw ApiException.conflicto(CodigosError.SESION_NO_ACTIVA_DECISION,
                    "La sesión no está activa.");
        }
        if (!autorizacionSesion.esDjResponsable(idUsuario, sesion)) {
            throw ApiException.prohibido(CodigosError.NO_ES_DJ_RESPONSABLE,
                    "Solo el DJ responsable y activo puede realizar esta acción.");
        }

        EstadoPropuesta anterior = propuesta.getEstado();
        EstadoPropuesta nuevo = estadoNuevo(accion, anterior);
        if (nuevo == null) {
            throw ApiException.conflicto(CodigosError.TRANSICION_NO_PERMITIDA,
                    "Acción o transición no permitida.");
        }
        if (EXIGEN_CANCION_ACTIVA.contains(accion) && !propuesta.getCancion().isActiva()) {
            throw ApiException.conflicto(CodigosError.CANCION_RETIRADA,
                    "La canción no está disponible.");
        }

        ColaMusical entradaCola = cola.findByIdPropuesta(idPropuesta).orElse(null);
        if (accion == AccionDecision.ENCOLAR) {
            entradaCola = new ColaMusical();
            entradaCola.setIdSesion(idSesion);
            entradaCola.setIdPropuesta(idPropuesta);
            entradaCola.setOrden(siguienteOrden(idSesion));
            entradaCola.setEstado(EstadoCola.EN_ESPERA);
            entradaCola.setFechaIncorporacion(Instant.now());
            cola.saveAndFlush(entradaCola);
        }

        if (accion == AccionDecision.INICIAR) {
            if (cola.countByIdSesionAndEstado(idSesion, EstadoCola.REPRODUCIENDO) > 0) {
                throw ApiException.conflicto(CodigosError.YA_HAY_REPRODUCCION,
                        "Ya existe una canción en reproducción.");
            }
            if (entradaCola == null || entradaCola.getEstado() != EstadoCola.EN_ESPERA) {
                throw ApiException.conflicto(CodigosError.COLA_NO_DISPONIBLE,
                        "La entrada de cola no está disponible.");
            }
            entradaCola.setEstado(EstadoCola.REPRODUCIENDO);

            HistorialReproduccion reproduccion = new HistorialReproduccion();
            reproduccion.setIdCola(entradaCola.getIdCola());
            reproduccion.setIdSesion(idSesion);
            reproduccion.setIdDiscoteca(sesion.getIdDiscoteca());
            reproduccion.setIdMembresiaDj(sesion.getIdMembresiaDj());
            reproduccion.setFechaInicio(Instant.now());
            reproduccion.setResultado(ResultadoReproduccion.EN_CURSO);
            historialReproduccion.save(reproduccion);
        }

        if (entradaCola != null && (accion == AccionDecision.FINALIZAR
                || accion == AccionDecision.OMITIR || accion == AccionDecision.RETIRAR)) {
            entradaCola.setEstado(estadoCola(accion));
        }

        if ((accion == AccionDecision.FINALIZAR || accion == AccionDecision.OMITIR)
                && anterior == EstadoPropuesta.REPRODUCIENDOSE && entradaCola != null) {
            HistorialReproduccion reproduccion = historialReproduccion
                    .findFirstByIdColaAndResultadoOrderByIdReproduccionDesc(
                            entradaCola.getIdCola(), ResultadoReproduccion.EN_CURSO)
                    .orElse(null);
            if (reproduccion != null) {
                reproduccion.setFechaFin(Instant.now());
                reproduccion.setResultado(accion == AccionDecision.FINALIZAR
                        ? ResultadoReproduccion.COMPLETADA
                        : ResultadoReproduccion.INTERRUMPIDA);
            }
        }

        propuesta.setEstado(nuevo);
        propuesta.setEstadoVotacion(nuevo == EstadoPropuesta.APROBADA
                ? EstadoVotacion.ABIERTA
                : EstadoVotacion.CERRADA);

        HistorialDecisionDj decision = new HistorialDecisionDj();
        decision.setIdPropuesta(idPropuesta);
        decision.setIdSesion(idSesion);
        decision.setIdDiscoteca(sesion.getIdDiscoteca());
        decision.setIdMembresiaDj(sesion.getIdMembresiaDj());
        decision.setAccion(accion);
        decision.setEstadoAnterior(anterior);
        decision.setEstadoNuevo(nuevo);
        decision.setMotivo(motivo);
        decision.setFechaDecision(Instant.now());
        historialDecisiones.save(decision);

        notificador.propuestaActualizada(idSesion, "propuestaActualizada",
                idPropuesta, nuevo.name());

        return new DecisionResponse(idPropuesta, accion.name(), nuevo.name());
    }

    @Transactional(readOnly = true)
    public List<DecisionHistorialDto> historial(int idUsuario, int idSesion) {
        SesionMusical sesion = sesiones.findById(idSesion)
                .orElseThrow(DecisionService::propuestaInexistente);

        boolean autorizado = autorizacionSesion.esDjResponsable(idUsuario, sesion)
                || autorizacion.administra(idUsuario, sesion.getIdDiscoteca());
        if (!autorizado) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "Solo el DJ o la administración pueden ver el historial.");
        }

        return historialDecisiones.historialConDj(idSesion).stream()
                .map(fila -> new DecisionHistorialDto(
                        ((Number) fila[0]).longValue(),
                        (Integer) fila[1],
                        (String) fila[2],
                        (String) fila[3],
                        ((AccionDecision) fila[4]).name(),
                        ((EstadoPropuesta) fila[5]).name(),
                        ((EstadoPropuesta) fila[6]).name(),
                        (String) fila[7],
                        (Instant) fila[8],
                        (String) fila[9]))
                .toList();
    }

    private int siguienteOrden(int idSesion) {
        Integer ultimo = cola.ultimoOrden(idSesion);
        return (ultimo == null ? 0 : ultimo) + 1;
    }

    private static AccionDecision accionDe(DecisionRequest peticion) {
        String texto = peticion == null || peticion.accion() == null
                ? ""
                : peticion.accion().trim().toUpperCase();
        try {
            return AccionDecision.valueOf(texto);
        } catch (IllegalArgumentException ex) {
            throw ApiException.solicitudInvalida(CodigosError.ACCION_INVALIDA,
                    "Acción no válida. Use APROBAR, POSPONER, RECHAZAR, ENCOLAR, "
                            + "INICIAR, FINALIZAR, OMITIR o RETIRAR.");
        }
    }

    private static String motivoDe(DecisionRequest peticion, AccionDecision accion) {
        String motivo = peticion == null || peticion.motivo() == null
                ? null
                : peticion.motivo().trim();
        if (motivo != null && motivo.isEmpty()) {
            motivo = null;
        }
        if (EXIGEN_MOTIVO.contains(accion) && motivo == null) {
            throw ApiException.solicitudInvalida(CodigosError.MOTIVO_REQUERIDO,
                    "La acción " + accion.name() + " exige un motivo.");
        }
        if (motivo != null && motivo.length() > 500) {
            motivo = motivo.substring(0, 500);
        }
        return motivo;
    }

    private static EstadoPropuesta estadoNuevo(AccionDecision accion, EstadoPropuesta anterior) {
        return switch (accion) {
            case APROBAR -> anterior == EstadoPropuesta.PENDIENTE
                    || anterior == EstadoPropuesta.POSPUESTA
                            ? EstadoPropuesta.APROBADA
                            : null;
            case POSPONER -> anterior == EstadoPropuesta.PENDIENTE
                    || anterior == EstadoPropuesta.APROBADA
                            ? EstadoPropuesta.POSPUESTA
                            : null;
            case RECHAZAR -> anterior == EstadoPropuesta.PENDIENTE
                    || anterior == EstadoPropuesta.APROBADA
                    || anterior == EstadoPropuesta.POSPUESTA
                            ? EstadoPropuesta.RECHAZADA
                            : null;
            case ENCOLAR -> anterior == EstadoPropuesta.APROBADA
                    ? EstadoPropuesta.EN_COLA
                    : null;
            case INICIAR -> anterior == EstadoPropuesta.EN_COLA
                    ? EstadoPropuesta.REPRODUCIENDOSE
                    : null;
            case FINALIZAR -> anterior == EstadoPropuesta.REPRODUCIENDOSE
                    ? EstadoPropuesta.REPRODUCIDA
                    : null;
            case OMITIR -> anterior == EstadoPropuesta.EN_COLA
                    || anterior == EstadoPropuesta.REPRODUCIENDOSE
                            ? EstadoPropuesta.OMITIDA
                            : null;
            case RETIRAR -> anterior == EstadoPropuesta.PENDIENTE
                    || anterior == EstadoPropuesta.APROBADA
                    || anterior == EstadoPropuesta.POSPUESTA
                    || anterior == EstadoPropuesta.EN_COLA
                            ? EstadoPropuesta.RETIRADA
                            : null;
        };
    }

    private static EstadoCola estadoCola(AccionDecision accion) {
        return switch (accion) {
            case FINALIZAR -> EstadoCola.REPRODUCIDA;
            case OMITIR -> EstadoCola.OMITIDA;
            case RETIRAR -> EstadoCola.RETIRADA;
            default -> throw new IllegalStateException("Acción sin estado de cola: " + accion);
        };
    }

    private static ApiException propuestaInexistente() {
        return ApiException.noEncontrado(CodigosError.PROPUESTA_INEXISTENTE,
                "La propuesta o la sesión no existe.");
    }
}
