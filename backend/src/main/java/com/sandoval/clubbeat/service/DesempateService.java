package com.sandoval.clubbeat.service;

import com.sandoval.clubbeat.dto.AbrirDesempateRequest;
import com.sandoval.clubbeat.dto.DesempateAbiertoResponse;
import com.sandoval.clubbeat.dto.DesempateCandidataDto;
import com.sandoval.clubbeat.dto.DesempateConsultadoResponse;
import com.sandoval.clubbeat.dto.DesempateEstadoDto;
import com.sandoval.clubbeat.dto.DesempateResultadoDto;
import com.sandoval.clubbeat.dto.DesempateVotoDetalleDto;
import com.sandoval.clubbeat.entity.ConfiguracionPropuesta;
import com.sandoval.clubbeat.entity.DesempateCandidata;
import com.sandoval.clubbeat.entity.DesempateCandidataId;
import com.sandoval.clubbeat.entity.DesempateRonda;
import com.sandoval.clubbeat.entity.DesempateVoto;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Participacion;
import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoRonda;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import com.sandoval.clubbeat.exception.ApiException;
import com.sandoval.clubbeat.exception.CodigosError;
import com.sandoval.clubbeat.repository.ConfiguracionPropuestaRepository;
import com.sandoval.clubbeat.repository.DesempateCandidataRepository;
import com.sandoval.clubbeat.repository.DesempateRondaRepository;
import com.sandoval.clubbeat.repository.DesempateVotoRepository;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.ParticipacionRepository;
import com.sandoval.clubbeat.repository.PropuestaRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.repository.VotoRepository;
import com.sandoval.clubbeat.security.AutorizacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Ronda de desempate: abre la votación de las propuestas empatadas, la congela,
 * recibe un voto por participante y resuelve la ganadora. Si el empate persiste
 * gana la propuesta más antigua, igual que el legado {@code sp_DesempateCerrar}.
 */
@Service
public class DesempateService {

    private static final short ID_CONFIGURACION = 1;
    private static final int DURACION_POR_DEFECTO = 90;

    private final SesionMusicalRepository sesiones;
    private final MembresiaRepository membresias;
    private final DesempateRondaRepository rondas;
    private final DesempateCandidataRepository candidatas;
    private final DesempateVotoRepository votosDesempate;
    private final PropuestaRepository propuestas;
    private final VotoRepository votos;
    private final ParticipacionRepository participaciones;
    private final ConfiguracionPropuestaRepository configuracion;
    private final SesionAutorizacionService autorizacionSesion;
    private final AutorizacionService autorizacion;
    private final SesionNotifier notificador;

    public DesempateService(SesionMusicalRepository sesiones, MembresiaRepository membresias,
            DesempateRondaRepository rondas, DesempateCandidataRepository candidatas,
            DesempateVotoRepository votosDesempate, PropuestaRepository propuestas,
            VotoRepository votos, ParticipacionRepository participaciones,
            ConfiguracionPropuestaRepository configuracion,
            SesionAutorizacionService autorizacionSesion, AutorizacionService autorizacion,
            SesionNotifier notificador) {
        this.sesiones = sesiones;
        this.membresias = membresias;
        this.rondas = rondas;
        this.candidatas = candidatas;
        this.votosDesempate = votosDesempate;
        this.propuestas = propuestas;
        this.votos = votos;
        this.participaciones = participaciones;
        this.configuracion = configuracion;
        this.autorizacionSesion = autorizacionSesion;
        this.autorizacion = autorizacion;
        this.notificador = notificador;
    }

    @Transactional
    public DesempateAbiertoResponse abrir(int idUsuario, int idSesion,
            AbrirDesempateRequest peticion) {

        SesionMusical sesion = bloquearSesion(idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede abrir un desempate.");
        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw ApiException.solicitudInvalida(CodigosError.SESION_NO_ACTIVA_PROPUESTA,
                    "La sesión no está activa.");
        }
        if (rondas.existsBySesion_IdSesionAndEstado(idSesion, EstadoRonda.ABIERTA)) {
            throw ApiException.conflicto(CodigosError.DESEMPATE_YA_ABIERTO,
                    "Ya hay una ronda de desempate abierta.");
        }

        List<Propuesta> abiertas = propuestas
                .findByIdSesionAndEstadoAndEstadoVotacionOrderByFechaPropuestaAscIdPropuestaAsc(
                        idSesion, EstadoPropuesta.APROBADA, EstadoVotacion.ABIERTA);
        Map<Integer, Integer> conteo = contarVotosNormales(idSesion);
        List<Propuesta> elegidas = resolverCandidatas(peticion, idSesion, abiertas, conteo);

        if (elegidas.size() < 2) {
            throw ApiException.conflicto(CodigosError.DESEMPATE_SIN_EMPATE,
                    "No hay empate que desempatar: se requieren al menos dos propuestas.");
        }

        Membresia membresiaDj = membresias.findById(sesion.getIdMembresiaDj())
                .orElseThrow(() -> ApiException.prohibido(CodigosError.SIN_PERMISO,
                        "La membresía del DJ responsable ya no está activa."));

        int duracion = configuracion.findById(ID_CONFIGURACION)
                .map(ConfiguracionPropuesta::getDuracionDesempateSegundos)
                .filter(Objects::nonNull)
                .orElse(DURACION_POR_DEFECTO);
        Instant ahora = Instant.now();
        Instant cierrePrevisto = ahora.plusSeconds(duracion);

        DesempateRonda ronda = new DesempateRonda();
        ronda.setSesion(sesion);
        ronda.setMembresiaDj(membresiaDj);
        ronda.setEstado(EstadoRonda.ABIERTA);
        ronda.setFechaApertura(ahora);
        ronda.setFechaCierrePrevista(cierrePrevisto);
        rondas.saveAndFlush(ronda);

        List<DesempateCandidata> congeladas = new ArrayList<>(elegidas.size());
        for (Propuesta propuesta : elegidas) {
            DesempateCandidata candidata = new DesempateCandidata();
            candidata.setId(new DesempateCandidataId(ronda.getIdRonda(),
                    propuesta.getIdPropuesta()));
            candidata.setIdSesion(idSesion);
            congeladas.add(candidata);
            propuesta.setEstadoVotacion(EstadoVotacion.CERRADA);
        }
        candidatas.saveAll(congeladas);

        notificador.desempateActualizado(idSesion, ronda.getIdRonda(), "desempateAbierto");

        List<DesempateCandidataDto> respuesta = elegidas.stream()
                .map(propuesta -> new DesempateCandidataDto(
                        propuesta.getIdPropuesta(),
                        propuesta.getCancion().getTitulo(),
                        propuesta.getCancion().getArtista(),
                        conteo.getOrDefault(propuesta.getIdPropuesta(), 0)))
                .toList();

        return new DesempateAbiertoResponse(ronda.getIdRonda(), cierrePrevisto, respuesta);
    }

    @Transactional
    public void votar(int idUsuario, int idSesion, int idRonda, int idPropuesta) {
        SesionMusical sesion = bloquearSesion(idSesion);
        DesempateRonda ronda = bloquearRonda(idRonda);
        comprobarSesionDeRonda(ronda, idSesion);

        if (ronda.getEstado() != EstadoRonda.ABIERTA) {
            throw ApiException.conflicto(CodigosError.DESEMPATE_CERRADO,
                    "La ronda de desempate ya está cerrada.");
        }
        if (sesion.getEstado() != EstadoSesion.ACTIVA) {
            throw ApiException.solicitudInvalida(CodigosError.SESION_NO_ACTIVA_PROPUESTA,
                    "La sesión no está activa.");
        }

        Participacion participacion = participaciones
                .findBySesion_IdSesionAndUsuario_IdUsuario(idSesion, idUsuario)
                .filter(fila -> fila.getEstado() == EstadoParticipacion.ACTIVA)
                .filter(fila -> fila.getUsuario().isActivo())
                .orElseThrow(() -> ApiException.prohibido(CodigosError.SIN_PARTICIPACION,
                        "No participa activamente en esta sesión."));

        if (!candidatas.existsById_IdRondaAndId_IdPropuesta(idRonda, idPropuesta)) {
            throw ApiException.solicitudInvalida(CodigosError.DESEMPATE_CANDIDATA_INVALIDA,
                    "La propuesta no es candidata en esta ronda.");
        }
        if (votosDesempate.existsByIdRondaAndIdParticipacion(
                idRonda, participacion.getIdParticipacion())) {
            throw ApiException.conflicto(CodigosError.DESEMPATE_VOTO_DUPLICADO,
                    "Ya votó en esta ronda de desempate.");
        }

        DesempateVoto voto = new DesempateVoto();
        voto.setIdRonda(idRonda);
        voto.setIdPropuesta(idPropuesta);
        voto.setIdParticipacion(participacion.getIdParticipacion());
        voto.setIdSesion(idSesion);
        voto.setFechaVoto(Instant.now());
        votosDesempate.saveAndFlush(voto);

        notificador.desempateActualizado(idSesion, idRonda, "votoDesempate");
    }

    @Transactional
    public List<DesempateResultadoDto> cerrar(int idUsuario, int idSesion, int idRonda) {
        SesionMusical sesion = bloquearSesion(idSesion);
        DesempateRonda ronda = bloquearRonda(idRonda);
        comprobarSesionDeRonda(ronda, idSesion);
        autorizacionSesion.exigirDjResponsable(idUsuario, sesion,
                "Solo el DJ responsable puede cerrar el desempate.");

        if (ronda.getEstado() != EstadoRonda.ABIERTA) {
            throw ApiException.conflicto(CodigosError.DESEMPATE_CERRADO,
                    "La ronda de desempate ya está cerrada.");
        }

        ronda.setEstado(EstadoRonda.CERRADA);
        ronda.setFechaCierre(Instant.now());
        rondas.saveAndFlush(ronda);

        List<DesempateResultadoDto> resultado = resultados(idSesion, idRonda);
        notificador.desempateActualizado(idSesion, idRonda, "desempateCerrado");
        return resultado;
    }

    @Transactional(readOnly = true)
    public DesempateConsultadoResponse consultar(int idUsuario, int idSesion) {
        SesionMusical sesion = sesiones.findById(idSesion)
                .orElseThrow(DesempateService::sesionInexistente);

        boolean autorizado = autorizacionSesion.esDjResponsable(idUsuario, sesion)
                || autorizacion.administra(idUsuario, sesion.getIdDiscoteca())
                || autorizacionSesion.tieneParticipacionActiva(idUsuario, idSesion);
        if (!autorizado) {
            throw ApiException.prohibido(CodigosError.SIN_PERMISO,
                    "No tiene acceso al desempate de esta sesión.");
        }

        Optional<DesempateRonda> ultima = rondas
                .findFirstBySesion_IdSesionAndEstadoOrderByIdRondaDesc(idSesion, EstadoRonda.ABIERTA);
        if (ultima.isEmpty()) {
            ultima = rondas.findFirstBySesion_IdSesionOrderByIdRondaDesc(idSesion);
        }
        if (ultima.isEmpty()) {
            return new DesempateConsultadoResponse(null, List.of());
        }

        DesempateRonda ronda = ultima.get();
        Instant ahora = Instant.now();
        int segundosRestantes = 0;
        if (ronda.getEstado() == EstadoRonda.ABIERTA
                && ronda.getFechaCierrePrevista() != null
                && ronda.getFechaCierrePrevista().isAfter(ahora)) {
            long restantes = Duration.between(ahora, ronda.getFechaCierrePrevista()).getSeconds();
            segundosRestantes = (int) Math.max(0, Math.min(restantes, Integer.MAX_VALUE));
        }

        DesempateEstadoDto estado = new DesempateEstadoDto(
                ronda.getIdRonda(), ronda.getEstado().name(), ronda.getFechaApertura(),
                ronda.getFechaCierre(), ronda.getFechaCierrePrevista(), segundosRestantes);

        Integer idParticipacion = participaciones
                .findBySesion_IdSesionAndUsuario_IdUsuario(idSesion, idUsuario)
                .map(Participacion::getIdParticipacion)
                .orElse(null);
        Set<Integer> misVotos = new HashSet<>();
        if (idParticipacion != null) {
            for (DesempateVoto voto : votosDesempate.findByIdRonda(ronda.getIdRonda())) {
                if (Objects.equals(voto.getIdParticipacion(), idParticipacion)) {
                    misVotos.add(voto.getIdPropuesta());
                }
            }
        }

        List<DesempateVotoDetalleDto> detalle = new ArrayList<>();
        for (FilaCandidata fila : filasCandidatas(ronda.getIdRonda())) {
            boolean ganadora = ronda.getEstado() == EstadoRonda.CERRADA && fila.posicion() == 1;
            detalle.add(new DesempateVotoDetalleDto(
                    fila.propuesta().getIdPropuesta(),
                    fila.propuesta().getCancion().getTitulo(),
                    fila.propuesta().getCancion().getArtista(),
                    fila.votos(),
                    misVotos.contains(fila.propuesta().getIdPropuesta()),
                    ganadora));
        }

        return new DesempateConsultadoResponse(estado, detalle);
    }

    /**
     * Cierra las rondas cuyo plazo venció. La invoca el planificador cada pocos
     * segundos; también se puede invocar a mano en pruebas.
     */
    @Transactional
    public int cerrarVencidas() {
        Instant ahora = Instant.now();
        List<DesempateRonda> vencidas = rondas
                .findByEstadoAndFechaCierrePrevistaLessThanEqual(EstadoRonda.ABIERTA, ahora);

        int cerradas = 0;
        for (DesempateRonda vencida : vencidas) {
            DesempateRonda ronda = rondas.buscarParaActualizar(vencida.getIdRonda()).orElse(null);
            if (ronda == null || ronda.getEstado() != EstadoRonda.ABIERTA) {
                continue;
            }
            ronda.setEstado(EstadoRonda.CERRADA);
            ronda.setFechaCierre(ahora);
            rondas.saveAndFlush(ronda);
            cerradas++;
            notificador.desempateActualizado(ronda.getSesion().getIdSesion(),
                    ronda.getIdRonda(), "desempateCerrado");
        }
        return cerradas;
    }

    private List<Propuesta> resolverCandidatas(AbrirDesempateRequest peticion, int idSesion,
            List<Propuesta> abiertas, Map<Integer, Integer> conteo) {

        List<Integer> ids = peticion == null || peticion.idPropuestas() == null
                ? List.of()
                : peticion.idPropuestas().stream()
                        .filter(Objects::nonNull)
                        .filter(id -> id > 0)
                        .distinct()
                        .toList();

        if (!ids.isEmpty()) {
            List<Propuesta> elegidas = new ArrayList<>(ids.size());
            for (Integer id : ids) {
                Propuesta propuesta = propuestas.findById(id)
                        .orElseThrow(() -> ApiException.solicitudInvalida(
                                CodigosError.DESEMPATE_CANDIDATA_INVALIDA,
                                "La propuesta no es candidata en esta ronda."));
                if (!Objects.equals(propuesta.getIdSesion(), idSesion)
                        || propuesta.getEstado() != EstadoPropuesta.APROBADA
                        || propuesta.getEstadoVotacion() != EstadoVotacion.ABIERTA) {
                    throw ApiException.solicitudInvalida(
                            CodigosError.DESEMPATE_CANDIDATA_INVALIDA,
                            "Las propuestas indicadas deben estar aprobadas y abiertas a votación en esta sesión.");
                }
                elegidas.add(propuesta);
            }
            elegidas.sort(ordenCandidatas(conteo));
            return elegidas;
        }

        Map<Integer, Integer> frecuencia = new HashMap<>();
        for (Propuesta propuesta : abiertas) {
            frecuencia.merge(conteo.getOrDefault(propuesta.getIdPropuesta(), 0), 1, Integer::sum);
        }
        int maximoEmpatado = frecuencia.entrySet().stream()
                .filter(entrada -> entrada.getValue() > 1)
                .mapToInt(Map.Entry::getKey)
                .max()
                .orElse(-1);
        if (maximoEmpatado < 0) {
            return List.of();
        }

        return abiertas.stream()
                .filter(propuesta -> conteo.getOrDefault(propuesta.getIdPropuesta(), 0)
                        == maximoEmpatado)
                .sorted(ordenCandidatas(conteo))
                .toList();
    }

    private static Comparator<Propuesta> ordenCandidatas(Map<Integer, Integer> conteo) {
        return Comparator
                .comparingInt((Propuesta propuesta) -> conteo.getOrDefault(
                        propuesta.getIdPropuesta(), 0))
                .reversed()
                .thenComparing(propuesta -> propuesta.getCancion().getTitulo());
    }

    private Map<Integer, Integer> contarVotosNormales(int idSesion) {
        Map<Integer, Integer> conteo = new HashMap<>();
        for (Object[] fila : votos.contarPorPropuesta(idSesion)) {
            conteo.put((Integer) fila[0], ((Number) fila[1]).intValue());
        }
        return conteo;
    }

    private List<DesempateResultadoDto> resultados(int idSesion, int idRonda) {
        List<DesempateResultadoDto> resultado = new ArrayList<>();
        for (FilaCandidata fila : filasCandidatas(idRonda)) {
            resultado.add(new DesempateResultadoDto(
                    idSesion,
                    idRonda,
                    fila.propuesta().getIdPropuesta(),
                    fila.propuesta().getCancion().getTitulo(),
                    fila.propuesta().getCancion().getArtista(),
                    fila.votos(),
                    fila.posicion() == 1));
        }
        return resultado;
    }

    /**
     * Orden estable del legado: votos descendentes y, si persiste el empate, la
     * propuesta más antigua (fecha y luego id).
     */
    private List<FilaCandidata> filasCandidatas(int idRonda) {
        List<FilaCandidata> filas = new ArrayList<>();
        for (DesempateCandidata candidata : candidatas.findById_IdRonda(idRonda)) {
            Propuesta propuesta = propuestas.findById(candidata.getId().getIdPropuesta())
                    .orElseThrow(() -> ApiException.noEncontrado(
                            CodigosError.DESEMPATE_CANDIDATA_INVALIDA,
                            "La propuesta de la ronda ya no existe."));
            int total = (int) votosDesempate.countByIdRondaAndIdPropuesta(
                    idRonda, propuesta.getIdPropuesta());
            filas.add(new FilaCandidata(propuesta, total, 0));
        }
        filas.sort(Comparator
                .comparingInt(FilaCandidata::votos).reversed()
                .thenComparing(fila -> fila.propuesta().getFechaPropuesta())
                .thenComparing(fila -> fila.propuesta().getIdPropuesta()));

        List<FilaCandidata> ordenadas = new ArrayList<>(filas.size());
        for (int i = 0; i < filas.size(); i++) {
            ordenadas.add(new FilaCandidata(filas.get(i).propuesta(), filas.get(i).votos(), i + 1));
        }
        return ordenadas;
    }

    private SesionMusical bloquearSesion(int idSesion) {
        return sesiones.findByIdForUpdate(idSesion)
                .orElseThrow(DesempateService::sesionInexistente);
    }

    private DesempateRonda bloquearRonda(int idRonda) {
        return rondas.buscarParaActualizar(idRonda)
                .orElseThrow(() -> ApiException.conflicto(CodigosError.DESEMPATE_CERRADO,
                        "La ronda de desempate no existe o ya está cerrada."));
    }

    private static void comprobarSesionDeRonda(DesempateRonda ronda, int idSesion) {
        if (!Objects.equals(ronda.getSesion().getIdSesion(), idSesion)) {
            throw ApiException.solicitudInvalida(CodigosError.DESEMPATE_OTRA_SESION,
                    "La ronda no pertenece a esa sesión.");
        }
    }

    private static ApiException sesionInexistente() {
        return ApiException.noEncontrado(CodigosError.DESEMPATE_SESION_INEXISTENTE,
                "La sesión no existe.");
    }

    private record FilaCandidata(Propuesta propuesta, int votos, int posicion) {
    }
}
