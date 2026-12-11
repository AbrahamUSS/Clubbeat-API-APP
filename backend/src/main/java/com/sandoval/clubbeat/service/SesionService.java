package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.CodigoAccesoResponse;
import com.sandoval.clubbeat.dto.CrearSesionRequest;
import com.sandoval.clubbeat.dto.MiParticipacionDto;
import com.sandoval.clubbeat.dto.SesionCreadaResponse;
import com.sandoval.clubbeat.dto.SesionDetalleDto;
import com.sandoval.clubbeat.dto.SesionDetalleResponse;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Participacion;
import com.sandoval.clubbeat.entity.Sala;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.enums.EstadoCola;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoRonda;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import com.sandoval.clubbeat.entity.enums.ResultadoReproduccion;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.ColaMusicalRepository;
import com.sandoval.clubbeat.repository.DesempateRondaRepository;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
import com.sandoval.clubbeat.repository.DjSalaRepository;
import com.sandoval.clubbeat.repository.HistorialReproduccionRepository;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.ParticipacionRepository;
import com.sandoval.clubbeat.repository.PropuestaRepository;
import com.sandoval.clubbeat.repository.SalaRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import com.sandoval.clubbeat.security.CodigoAccesoService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class SesionService {

    private static final List<EstadoSesion> EN_CURSO =
            List.of(EstadoSesion.ACTIVA, EstadoSesion.PAUSADA);
    private static final List<EstadoPropuesta> PROPUESTAS_ABIERTAS =
            List.of(EstadoPropuesta.PENDIENTE, EstadoPropuesta.APROBADA,
                    EstadoPropuesta.POSPUESTA);
    private static final List<EstadoPropuesta> PROPUESTAS_POR_CERRAR =
            List.of(EstadoPropuesta.PENDIENTE, EstadoPropuesta.APROBADA,
                    EstadoPropuesta.POSPUESTA, EstadoPropuesta.EN_COLA);

    private final SesionMusicalRepository sesiones;
    private final SalaRepository salas;
    private final DiscotecaRepository discotecas;
    private final MembresiaRepository membresias;
    private final DjSalaRepository djSalas;
    private final UsuarioRepository usuarios;
    private final ParticipacionRepository participaciones;
    private final PropuestaRepository propuestas;
    private final ColaMusicalRepository cola;
    private final HistorialReproduccionRepository historial;
    private final DesempateRondaRepository desempates;
    private final CodigoAccesoService codigos;
    private final SesionAutorizacionService autorizacionSesion;
    private final AutorizacionService autorizacion;
    private final SesionNotifier notificador;

    public SesionService(SesionMusicalRepository sesiones, SalaRepository salas,
            DiscotecaRepository discotecas, MembresiaRepository membresias,
            DjSalaRepository djSalas, UsuarioRepository usuarios,
            ParticipacionRepository participaciones, PropuestaRepository propuestas,
            ColaMusicalRepository cola, HistorialReproduccionRepository historial,
            DesempateRondaRepository desempates, CodigoAccesoService codigos,
            SesionAutorizacionService autorizacionSesion, AutorizacionService autorizacion,
            SesionNotifier notificador) {
        this.sesiones = sesiones;
        this.salas = salas;
        this.discotecas = discotecas;
        this.membresias = membresias;
        this.djSalas = djSalas;
        this.usuarios = usuarios;
        this.participaciones = participaciones;
        this.propuestas = propuestas;
        this.cola = cola;
        this.historial = historial;
        this.desempates = desempates;
        this.codigos = codigos;
        this.autorizacionSesion = autorizacionSesion;
        this.autorizacion = autorizacion;
        this.notificador = notificador;
    }

    @Transactional
    public SesionCreadaResponse crear(int idUsuario, CrearSesionRequest peticion) {
        String nombre = peticion == null || peticion.nombre() == null
                ? ""
                : peticion.nombre().trim();
        if (nombre.isEmpty() || nombre.length() > 150) {
            throw ApiException.solicitudInvalida(CodigosError.SESION_INVALIDA,
                    "El nombre de la sesión es obligatorio (máximo 150 caracteres).");
        }

        Sala sala = salas.findById(peticion.idSala())
                .filter(encontrada -> encontrada.getDiscoteca().isActiva())
                .orElseThrow(() -> ApiException.noEncontrado(CodigosError.SALA_INEXISTENTE,
                        "La sala no existe o su discoteca está inactiva."));
        if (!sala.isActiva()) {
            throw ApiException.solicitudInvalida(CodigosError.SALA_INACTIVA,
                    "La sala está inactiva.");
        }

        usuarios.findById(idUsuario)
                .filter(Usuario::isActivo)
                .orElseThrow(SesionService::noEsDj);

        Membresia membresiaDj = membresias
                .findFirstByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRolAndActivaTrueOrderByIdMembresiaDesc(
                        idUsuario, sala.getDiscoteca().getIdDiscoteca(), RolMembresia.DJ)
                .orElseThrow(SesionService::noEsDj);

        boolean asignado = djSalas.existsBySala_IdSalaAndMembresiaDj_IdMembresiaAndActivaTrue(
                sala.getIdSala(), membresiaDj.getIdMembresia());
        if (!asignado) {
            throw ApiException.prohibido(CodigosError.DJ_NO_ASIGNADO,
                    "El DJ no está asignado a esta sala.");
        }

        SesionMusical sesion = new SesionMusical();
        sesion.setIdDiscoteca(sala.getDiscoteca().getIdDiscoteca());
        sesion.setIdSala(sala.getIdSala());
        sesion.setIdMembresiaDj(membresiaDj.getIdMembresia());
        sesion.setNombre(nombre);
        sesion.setEstado(EstadoSesion.PROGRAMADA);
        sesion.setInicioProgramado(Optional.ofNullable(peticion.inicioProgramado())
                .orElseGet(Instant::now));
        sesiones.saveAndFlush(sesion);

        return new SesionCreadaResponse(sesion.getIdSesion());
    }

    @Transactional
    public CodigoAccesoResponse abrir(int idUsuario, int idSesion) {
        SesionMusical sesion = bloquear(idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede abrir la sesión.");

        if (sesion.getEstado() != EstadoSesion.PROGRAMADA) {
            throw ApiException.solicitudInvalida(CodigosError.TRANSICION_INVALIDA,
                    "Solo se puede abrir una sesión programada.");
        }

        CodigoAccesoService.CodigoGenerado codigo = codigos.generar();
        if (codigo.hash() == null || codigo.hash().length != 32
                || codigo.expira() == null || !codigo.expira().isAfter(Instant.now())) {
            throw ApiException.solicitudInvalida(CodigosError.CODIGO_INVALIDO,
                    "El código de acceso no es válido.");
        }

        boolean salaOcupada = sesiones.existsByIdSalaAndEstadoIn(
                sesion.getIdSala(), EN_CURSO);
        if (salaOcupada) {
            throw salaOcupada();
        }

        Instant ahora = Instant.now();
        sesion.setEstado(EstadoSesion.ACTIVA);
        sesion.setFechaInicioReal(ahora);
        sesion.setHashCodigoAcceso(codigo.hash());
        sesion.setExpiracionCodigoAcceso(codigo.expira());

        try {
            sesiones.saveAndFlush(sesion);
        } catch (DataIntegrityViolationException ex) {
            throw salaOcupada();
        }

        notificador.sesionActualizada(idSesion, EstadoSesion.ACTIVA);
        return new CodigoAccesoResponse(codigo.codigo(), codigo.expira());
    }

    @Transactional
    public CodigoAccesoResponse regenerarCodigo(int idUsuario, int idSesion) {
        SesionMusical sesion = bloquear(idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede generar el código.");

        if (sesion.getEstado() != EstadoSesion.ACTIVA
                && sesion.getEstado() != EstadoSesion.PAUSADA) {
            throw ApiException.solicitudInvalida(CodigosError.TRANSICION_INVALIDA,
                    "Solo se puede generar código en una sesión activa o pausada.");
        }

        CodigoAccesoService.CodigoGenerado codigo = codigos.generar();
        if (codigo.hash() == null || codigo.hash().length != 32
                || codigo.expira() == null || !codigo.expira().isAfter(Instant.now())) {
            throw ApiException.solicitudInvalida(CodigosError.CODIGO_INVALIDO,
                    "El código de acceso no es válido.");
        }

        sesion.setHashCodigoAcceso(codigo.hash());
        sesion.setExpiracionCodigoAcceso(codigo.expira());
        sesiones.saveAndFlush(sesion);

        return new CodigoAccesoResponse(codigo.codigo(), codigo.expira());
    }

    @Transactional
    public void pausar(int idUsuario, int idSesion) {
        SesionMusical sesion = bloquear(idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede pausar la sesión.");

        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw ApiException.solicitudInvalida(CodigosError.TRANSICION_INVALIDA,
                    "Solo se puede pausar una sesión activa.");
        }

        sesion.setEstado(EstadoSesion.PAUSADA);
        sesiones.saveAndFlush(sesion);
        notificador.sesionActualizada(idSesion, EstadoSesion.PAUSADA);
    }

    @Transactional
    public void reanudar(int idUsuario, int idSesion) {
        SesionMusical sesion = bloquear(idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede reanudar la sesión.");

        if (sesion.getEstado() != EstadoSesion.PAUSADA) {
            throw ApiException.solicitudInvalida(CodigosError.TRANSICION_INVALIDA,
                    "Solo se puede reanudar una sesión pausada.");
        }

        Instant expiracion = sesion.getExpiracionCodigoAcceso();
        if (expiracion == null || !expiracion.isAfter(Instant.now())) {
            throw ApiException.solicitudInvalida(CodigosError.CODIGO_INVALIDO,
                    "El código de acceso caducó. Genere uno nuevo.");
        }

        sesion.setEstado(EstadoSesion.ACTIVA);
        sesiones.saveAndFlush(sesion);
        notificador.sesionActualizada(idSesion, EstadoSesion.ACTIVA);
    }

    @Transactional
    public void cancelar(int idUsuario, int idSesion) {
        SesionMusical sesion = bloquear(idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede cancelar la sesión.");

        if (sesion.getEstado() != EstadoSesion.PROGRAMADA) {
            throw ApiException.solicitudInvalida(CodigosError.TRANSICION_INVALIDA,
                    "Solo se puede cancelar una sesión programada.");
        }

        sesion.setEstado(EstadoSesion.CANCELADA);
        sesion.setHashCodigoAcceso(null);
        sesion.setExpiracionCodigoAcceso(null);
        sesiones.saveAndFlush(sesion);
        notificador.sesionActualizada(idSesion, EstadoSesion.CANCELADA);
    }

    @Transactional
    public void cerrar(int idUsuario, int idSesion) {
        SesionMusical sesion = bloquear(idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede cerrar la sesión.");

        if (sesion.getEstado() != EstadoSesion.ACTIVA
                && sesion.getEstado() != EstadoSesion.PAUSADA) {
            throw ApiException.solicitudInvalida(CodigosError.TRANSICION_INVALIDA,
                    "Solo se puede cerrar una sesión activa o pausada.");
        }

        Instant ahora = Instant.now();
        limpiarDatosAbiertos(idSesion, ahora);
        sesion.setEstado(EstadoSesion.FINALIZADA);
        sesion.setFechaFinReal(ahora);
        sesion.setHashCodigoAcceso(null);
        sesion.setExpiracionCodigoAcceso(null);
        sesiones.saveAndFlush(sesion);

        notificador.sesionActualizada(idSesion, EstadoSesion.FINALIZADA);
    }

    @Transactional
    public void liberar(int idUsuario, int idSesion) {
        SesionMusical sesion = bloquear(idSesion);
        if (!autorizacion.administra(idUsuario, sesion.getIdDiscoteca())) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "Solo la administración de la discoteca puede liberar la sesión.");
        }

        if (sesion.getEstado() != EstadoSesion.PROGRAMADA
                && sesion.getEstado() != EstadoSesion.ACTIVA
                && sesion.getEstado() != EstadoSesion.PAUSADA) {
            throw ApiException.solicitudInvalida(CodigosError.TRANSICION_INVALIDA,
                    "Solo se puede liberar una sesión programada, activa o pausada.");
        }

        Instant ahora = Instant.now();
        limpiarDatosAbiertos(idSesion, ahora);
        sesion.setEstado(EstadoSesion.CANCELADA);
        sesion.setFechaFinReal(sesion.getFechaInicioReal() == null ? null : ahora);
        sesion.setHashCodigoAcceso(null);
        sesion.setExpiracionCodigoAcceso(null);
        sesiones.saveAndFlush(sesion);

        notificador.sesionActualizada(idSesion, EstadoSesion.CANCELADA);
    }

    @Transactional(readOnly = true)
    public SesionDetalleResponse consultar(int idUsuario, int idSesion) {
        SesionMusical sesion = sesiones.findById(idSesion)
                .orElseThrow(SesionService::sesionInexistente);

        boolean autorizado = autorizacionSesion.esDjResponsable(idUsuario, sesion)
                || autorizacion.administra(idUsuario, sesion.getIdDiscoteca())
                || autorizacionSesion.tieneParticipacionNoRetirada(idUsuario, idSesion);
        if (!autorizado) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "No tiene acceso a esta sesión.");
        }

        String discoteca = discotecas.findById(sesion.getIdDiscoteca())
                .map(Discoteca::getNombre)
                .orElse("");
        String sala = salas.findById(sesion.getIdSala())
                .map(Sala::getNombre)
                .orElse("");
        String dj = membresias.findById(sesion.getIdMembresiaDj())
                .map(Membresia::getUsuario)
                .map(Usuario::getNombre)
                .orElse("");

        int participantesActivos = (int) participaciones
                .countBySesion_IdSesionAndEstado(idSesion, EstadoParticipacion.ACTIVA);
        int propuestasAbiertas = (int) propuestas
                .countByIdSesionAndEstadoIn(idSesion, PROPUESTAS_ABIERTAS);
        int enCola = (int) cola.countByIdSesionAndEstado(idSesion, EstadoCola.EN_ESPERA);

        SesionDetalleDto detalle = new SesionDetalleDto(
                sesion.getIdSesion(), sesion.getNombre(), sesion.getEstado().name(),
                sesion.getIdDiscoteca(), discoteca, sesion.getIdSala(), sala,
                sesion.getInicioProgramado(), sesion.getFechaInicioReal(),
                sesion.getFechaFinReal(), sesion.getExpiracionCodigoAcceso(),
                dj, participantesActivos, propuestasAbiertas, enCola);

        MiParticipacionDto mia = participaciones
                .findBySesion_IdSesionAndUsuario_IdUsuario(idSesion, idUsuario)
                .map(participacion -> new MiParticipacionDto(
                        participacion.getIdParticipacion(),
                        participacion.getEstado().name(),
                        participacion.getFechaIngreso(),
                        participacion.getFechaSalida()))
                .orElse(null);

        return new SesionDetalleResponse(detalle, mia);
    }

    /** Bloquea la sesión para serializar las transiciones de estado. */
    private SesionMusical bloquear(int idSesion) {
        return sesiones.findByIdForUpdate(idSesion)
                .orElseThrow(SesionService::sesionInexistente);
    }

    /**
     * Limpieza atómica compartida por cierre y liberación administrativa:
     * reproducción, cola, propuestas, ronda de desempate y participaciones.
     */
    private void limpiarDatosAbiertos(int idSesion, Instant ahora) {
        historial.cerrarEnCurso(idSesion, ahora,
                ResultadoReproduccion.EN_CURSO, ResultadoReproduccion.COMPLETADA);
        cola.marcarReproducidas(idSesion, EstadoCola.REPRODUCIENDO, EstadoCola.REPRODUCIDA);
        cola.retirarEnEspera(idSesion, EstadoCola.EN_ESPERA, EstadoCola.RETIRADA);
        propuestas.cerrarEnReproduccion(idSesion, EstadoPropuesta.REPRODUCIENDOSE,
                EstadoPropuesta.REPRODUCIDA, EstadoVotacion.CERRADA);
        propuestas.cerrarAbiertas(idSesion, PROPUESTAS_POR_CERRAR,
                EstadoPropuesta.CERRADA, EstadoVotacion.CERRADA);
        desempates.cerrarAbiertas(idSesion, ahora, EstadoRonda.ABIERTA, EstadoRonda.CERRADA);
        participaciones.retirarActivas(idSesion, ahora,
                EstadoParticipacion.ACTIVA, EstadoParticipacion.RETIRADA);
    }

    private static ApiException sesionInexistente() {
        return ApiException.noEncontrado(CodigosError.SESION_INEXISTENTE,
                "La sesión no existe.");
    }

    private static ApiException salaOcupada() {
        return ApiException.conflicto(CodigosError.SALA_OCUPADA,
                "La sala ya tiene una sesión activa.");
    }

    private static ApiException noEsDj() {
        return ApiException.prohibido(CodigosError.NO_ES_DJ,
                "No es DJ activo de esta discoteca.");
    }
}
