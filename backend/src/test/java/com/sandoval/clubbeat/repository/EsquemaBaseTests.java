package com.sandoval.clubbeat.repository;

import com.sandoval.clubbeat.entity.Cancion;
import com.sandoval.clubbeat.entity.ColaMusical;
import com.sandoval.clubbeat.entity.ConfiguracionPropuesta;
import com.sandoval.clubbeat.entity.DesempateCandidata;
import com.sandoval.clubbeat.entity.DesempateCandidataId;
import com.sandoval.clubbeat.entity.DesempateRonda;
import com.sandoval.clubbeat.entity.DesempateVoto;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.entity.DjSala;
import com.sandoval.clubbeat.entity.HistorialDecisionDj;
import com.sandoval.clubbeat.entity.HistorialReproduccion;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Participacion;
import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.Sala;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.Voto;
import com.sandoval.clubbeat.entity.enums.AccionDecision;
import com.sandoval.clubbeat.entity.enums.EstadoCola;
import com.sandoval.clubbeat.entity.enums.EstadoParticipacion;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoRonda;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import com.sandoval.clubbeat.entity.enums.ResultadoReproduccion;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EsquemaBaseTests {

    @Autowired private JdbcTemplate jdbc;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private DiscotecaRepository discotecaRepository;
    @Autowired private SalaRepository salaRepository;
    @Autowired private MembresiaRepository membresiaRepository;
    @Autowired private SesionMusicalRepository sesionMusicalRepository;
    @Autowired private ParticipacionRepository participacionRepository;
    @Autowired private CancionRepository cancionRepository;
    @Autowired private PropuestaRepository propuestaRepository;
    @Autowired private VotoRepository votoRepository;
    @Autowired private ColaMusicalRepository colaMusicalRepository;
    @Autowired private HistorialReproduccionRepository historialReproduccionRepository;
    @Autowired private HistorialDecisionDjRepository historialDecisionDjRepository;
    @Autowired private ConfiguracionPropuestaRepository configuracionPropuestaRepository;
    @Autowired private DesempateRondaRepository desempateRondaRepository;
    @Autowired private DesempateCandidataRepository desempateCandidataRepository;
    @Autowired private DesempateVotoRepository desempateVotoRepository;
    @Autowired private DjSalaRepository djSalaRepository;

    @Test
    void esquemaTieneLas17TablasDeNegocio() {
        Integer tablas = jdbc.queryForObject("""
                select count(*)
                from information_schema.tables
                where table_schema = 'public'
                  and table_type = 'BASE TABLE'
                  and table_name <> 'flyway_schema_history'
                """, Integer.class);

        assertEquals(17, tablas);
    }

    @Test
    void datosInicialesCoincidenConLaConfiguracionAcordada() {
        ConfiguracionPropuesta configuracion = configuracionPropuestaRepository.findById((short) 1)
                .orElseThrow();
        assertEquals(3, configuracion.getMaxPropuestasPorParticipante());
        assertEquals(60, configuracion.getSegundosEntrePropuestas());
        assertEquals(90, configuracion.getDuracionDesempateSegundos());

        assertTrue(usuarioRepository.findByCorreo("demo@clubbeat.local").isPresent());
        assertTrue(jdbc.queryForObject("""
                select count(*)
                from sala s
                join discoteca d on d.id_discoteca = s.id_discoteca
                where d.nombre = 'ClubBeat Demo' and s.nombre = 'Sala Principal'
                """, Integer.class) == 1);
    }

    @Test
    void persisteElFlujoCompletoConTodasLasRelaciones() {
        Contexto ctx = crearContexto();

        Propuesta propuesta = nuevaPropuesta(ctx, ctx.cancion());
        Voto voto = new Voto();
        voto.setIdSesion(ctx.sesion().getIdSesion());
        voto.setIdPropuesta(propuesta.getIdPropuesta());
        voto.setIdParticipacion(ctx.participacion().getIdParticipacion());
        voto.setFechaVoto(Instant.now());
        votoRepository.saveAndFlush(voto);

        ColaMusical cola = new ColaMusical();
        cola.setIdSesion(ctx.sesion().getIdSesion());
        cola.setIdPropuesta(propuesta.getIdPropuesta());
        cola.setOrden(1);
        cola.setEstado(EstadoCola.EN_ESPERA);
        cola.setFechaIncorporacion(Instant.now());
        colaMusicalRepository.saveAndFlush(cola);

        HistorialReproduccion reproduccion = new HistorialReproduccion();
        reproduccion.setIdCola(cola.getIdCola());
        reproduccion.setIdSesion(ctx.sesion().getIdSesion());
        reproduccion.setIdDiscoteca(ctx.discoteca().getIdDiscoteca());
        reproduccion.setIdMembresiaDj(ctx.membresiaDj().getIdMembresia());
        reproduccion.setFechaInicio(Instant.now());
        reproduccion.setFechaFin(Instant.now().plusSeconds(120));
        reproduccion.setResultado(ResultadoReproduccion.COMPLETADA);
        historialReproduccionRepository.saveAndFlush(reproduccion);

        HistorialDecisionDj decision = new HistorialDecisionDj();
        decision.setIdPropuesta(propuesta.getIdPropuesta());
        decision.setIdSesion(ctx.sesion().getIdSesion());
        decision.setIdDiscoteca(ctx.discoteca().getIdDiscoteca());
        decision.setIdMembresiaDj(ctx.membresiaDj().getIdMembresia());
        decision.setAccion(AccionDecision.APROBAR);
        decision.setEstadoAnterior(EstadoPropuesta.PENDIENTE);
        decision.setEstadoNuevo(EstadoPropuesta.APROBADA);
        decision.setFechaDecision(Instant.now());
        historialDecisionDjRepository.saveAndFlush(decision);

        DesempateRonda ronda = new DesempateRonda();
        ronda.setSesion(ctx.sesion());
        ronda.setMembresiaDj(ctx.membresiaDj());
        ronda.setEstado(EstadoRonda.ABIERTA);
        ronda.setFechaApertura(Instant.now());
        ronda.setFechaCierrePrevista(Instant.now().plusSeconds(90));
        desempateRondaRepository.saveAndFlush(ronda);

        DesempateCandidata candidata = new DesempateCandidata();
        candidata.setId(new DesempateCandidataId(ronda.getIdRonda(), propuesta.getIdPropuesta()));
        candidata.setIdSesion(ctx.sesion().getIdSesion());
        desempateCandidataRepository.saveAndFlush(candidata);

        DesempateVoto votoDesempate = new DesempateVoto();
        votoDesempate.setIdRonda(ronda.getIdRonda());
        votoDesempate.setIdPropuesta(propuesta.getIdPropuesta());
        votoDesempate.setIdParticipacion(ctx.participacion().getIdParticipacion());
        votoDesempate.setIdSesion(ctx.sesion().getIdSesion());
        votoDesempate.setFechaVoto(Instant.now());
        desempateVotoRepository.saveAndFlush(votoDesempate);

        DjSala asignacion = new DjSala();
        asignacion.setSala(ctx.sala());
        asignacion.setMembresiaDj(ctx.membresiaDj());
        asignacion.setActiva(true);
        asignacion.setFechaAsignacion(Instant.now());
        djSalaRepository.saveAndFlush(asignacion);

        assertNotNull(propuesta.getIdPropuesta());
        assertEquals(1, votoRepository.countByIdPropuesta(propuesta.getIdPropuesta()));
        assertEquals(1, colaMusicalRepository.findByIdSesionOrderByOrdenAsc(
                ctx.sesion().getIdSesion()).size());
        assertEquals(1, historialReproduccionRepository
                .findByIdSesionOrderByFechaInicioDesc(ctx.sesion().getIdSesion()).size());
        assertEquals(1, historialDecisionDjRepository
                .findByIdPropuestaOrderByFechaDecisionDesc(propuesta.getIdPropuesta()).size());
        assertEquals(1, desempateCandidataRepository.countById_IdRonda(ronda.getIdRonda()));
        assertEquals(1, desempateVotoRepository.findByIdRonda(ronda.getIdRonda()).size());
        assertEquals(1, djSalaRepository.findBySala_IdSala(ctx.sala().getIdSala()).size());
    }

    @Test
    void rechazaVotoDuplicadoDelMismoParticipante() {
        Contexto ctx = crearContexto();
        Propuesta propuesta = nuevaPropuesta(ctx, ctx.cancion());

        Voto voto = new Voto();
        voto.setIdSesion(ctx.sesion().getIdSesion());
        voto.setIdPropuesta(propuesta.getIdPropuesta());
        voto.setIdParticipacion(ctx.participacion().getIdParticipacion());
        voto.setFechaVoto(Instant.now());
        votoRepository.saveAndFlush(voto);

        Voto duplicado = new Voto();
        duplicado.setIdSesion(ctx.sesion().getIdSesion());
        duplicado.setIdPropuesta(propuesta.getIdPropuesta());
        duplicado.setIdParticipacion(ctx.participacion().getIdParticipacion());
        duplicado.setFechaVoto(Instant.now());

        assertThrows(DataIntegrityViolationException.class, () -> votoRepository.saveAndFlush(duplicado));
    }

    @Test
    void rechazaPropuestaDuplicadaDeLaMismaCancionEnLaSesion() {
        Contexto ctx = crearContexto();
        nuevaPropuesta(ctx, ctx.cancion());

        assertThrows(DataIntegrityViolationException.class,
                () -> propuestaRepository.saveAndFlush(nuevaPropuesta(ctx, ctx.cancion())));
    }

    @Test
    void rechazaDosSesionesActivasEnLaMismaSala() {
        Contexto ctx = crearContexto();

        SesionMusical segunda = new SesionMusical();
        segunda.setIdDiscoteca(ctx.discoteca().getIdDiscoteca());
        segunda.setIdSala(ctx.sala().getIdSala());
        segunda.setIdMembresiaDj(ctx.membresiaDj().getIdMembresia());
        segunda.setNombre("Segunda sesión activa");
        segunda.setEstado(EstadoSesion.ACTIVA);
        segunda.setInicioProgramado(Instant.now());

        assertThrows(DataIntegrityViolationException.class,
                () -> sesionMusicalRepository.saveAndFlush(segunda));
    }

    @Test
    void rechazaVotoCruzadoEntreSesiones() {
        Contexto ctx = crearContexto();

        SesionMusical otraSesion = new SesionMusical();
        otraSesion.setIdDiscoteca(ctx.discoteca().getIdDiscoteca());
        otraSesion.setIdSala(ctx.sala().getIdSala());
        otraSesion.setIdMembresiaDj(ctx.membresiaDj().getIdMembresia());
        otraSesion.setNombre("Otra sesión programada");
        otraSesion.setEstado(EstadoSesion.PROGRAMADA);
        otraSesion.setInicioProgramado(Instant.now().plusSeconds(3600));
        sesionMusicalRepository.saveAndFlush(otraSesion);

        Participacion otraParticipacion = new Participacion();
        otraParticipacion.setSesion(otraSesion);
        otraParticipacion.setUsuario(ctx.usuario());
        otraParticipacion.setEstado(EstadoParticipacion.ACTIVA);
        otraParticipacion.setFechaIngreso(Instant.now());
        participacionRepository.saveAndFlush(otraParticipacion);

        Propuesta propuestaAjena = new Propuesta();
        propuestaAjena.setIdSesion(otraSesion.getIdSesion());
        propuestaAjena.setIdParticipacion(otraParticipacion.getIdParticipacion());
        propuestaAjena.setCancion(ctx.cancion());
        propuestaAjena.setEstado(EstadoPropuesta.PENDIENTE);
        propuestaAjena.setEstadoVotacion(EstadoVotacion.CERRADA);
        propuestaAjena.setFechaPropuesta(Instant.now());
        propuestaRepository.saveAndFlush(propuestaAjena);

        Voto cruzado = new Voto();
        cruzado.setIdSesion(ctx.sesion().getIdSesion());
        cruzado.setIdPropuesta(propuestaAjena.getIdPropuesta());
        cruzado.setIdParticipacion(otraParticipacion.getIdParticipacion());
        cruzado.setFechaVoto(Instant.now());

        assertThrows(DataIntegrityViolationException.class, () -> votoRepository.saveAndFlush(cruzado));
    }

    @Test
    void rechazaVotacionAbiertaEnPropuestaNoAprobada() {
        Contexto ctx = crearContexto();

        Propuesta invalida = new Propuesta();
        invalida.setIdSesion(ctx.sesion().getIdSesion());
        invalida.setIdParticipacion(ctx.participacion().getIdParticipacion());
        invalida.setCancion(ctx.cancion());
        invalida.setEstado(EstadoPropuesta.PENDIENTE);
        invalida.setEstadoVotacion(EstadoVotacion.ABIERTA);
        invalida.setFechaPropuesta(Instant.now());

        assertThrows(DataIntegrityViolationException.class,
                () -> propuestaRepository.saveAndFlush(invalida));
    }

    private Contexto crearContexto() {
        String sufijo = UUID.randomUUID().toString();

        Usuario usuario = new Usuario();
        usuario.setNombre("Asistente Prueba");
        usuario.setCorreo("asistente-" + sufijo + "@clubbeat.local");
        usuario.setHashContrasena("$2a$12$hashDePruebaNoUsableEnProduccion");
        usuario.setEsAdministradorGeneral(false);
        usuario.setActivo(true);
        usuario.setFechaRegistro(Instant.now());
        usuarioRepository.saveAndFlush(usuario);

        Discoteca discoteca = new Discoteca();
        discoteca.setNombre("Discoteca Prueba " + sufijo);
        discoteca.setDescripcion("Discoteca de pruebas");
        discoteca.setDireccion("Dirección de pruebas");
        discoteca.setActiva(true);
        discoteca.setFechaRegistro(Instant.now());
        discotecaRepository.saveAndFlush(discoteca);

        Sala sala = new Sala();
        sala.setDiscoteca(discoteca);
        sala.setNombre("Sala Prueba " + sufijo);
        sala.setDescripcion("Sala de pruebas");
        sala.setActiva(true);
        salaRepository.saveAndFlush(sala);

        Membresia membresia = new Membresia();
        membresia.setUsuario(usuario);
        membresia.setDiscoteca(discoteca);
        membresia.setRol(RolMembresia.DJ);
        membresia.setActiva(true);
        membresia.setFechaAsignacion(Instant.now());
        membresiaRepository.saveAndFlush(membresia);

        SesionMusical sesion = new SesionMusical();
        sesion.setIdDiscoteca(discoteca.getIdDiscoteca());
        sesion.setIdSala(sala.getIdSala());
        sesion.setIdMembresiaDj(membresia.getIdMembresia());
        sesion.setNombre("Sesión de prueba " + sufijo);
        sesion.setEstado(EstadoSesion.ACTIVA);
        sesion.setInicioProgramado(Instant.now());
        sesionMusicalRepository.saveAndFlush(sesion);

        Participacion participacion = new Participacion();
        participacion.setSesion(sesion);
        participacion.setUsuario(usuario);
        participacion.setEstado(EstadoParticipacion.ACTIVA);
        participacion.setFechaIngreso(Instant.now());
        participacionRepository.saveAndFlush(participacion);

        Cancion cancion = new Cancion();
        cancion.setTitulo("Canción de prueba " + sufijo);
        cancion.setArtista("Artista de prueba");
        cancion.setVersion("Original");
        cancion.setGenero("Electrónica");
        cancion.setDuracionSegundos(180);
        cancion.setActiva(true);
        cancionRepository.saveAndFlush(cancion);

        return new Contexto(usuario, discoteca, sala, membresia, sesion, participacion, cancion);
    }

    private Propuesta nuevaPropuesta(Contexto ctx, Cancion cancion) {
        Propuesta propuesta = new Propuesta();
        propuesta.setIdSesion(ctx.sesion().getIdSesion());
        propuesta.setIdParticipacion(ctx.participacion().getIdParticipacion());
        propuesta.setCancion(cancion);
        propuesta.setEstado(EstadoPropuesta.PENDIENTE);
        propuesta.setEstadoVotacion(EstadoVotacion.CERRADA);
        propuesta.setFechaPropuesta(Instant.now());
        return propuestaRepository.saveAndFlush(propuesta);
    }

    private record Contexto(
            Usuario usuario,
            Discoteca discoteca,
            Sala sala,
            Membresia membresiaDj,
            SesionMusical sesion,
            Participacion participacion,
            Cancion cancion) {
    }
}
