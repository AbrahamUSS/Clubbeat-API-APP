package com.sandoval.clubbeat.controller;

import com.jayway.jsonpath.JsonPath;
import com.sandoval.clubbeat.entity.Cancion;
import com.sandoval.clubbeat.entity.ColaMusical;
import com.sandoval.clubbeat.entity.DesempateRonda;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.entity.HistorialReproduccion;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.Sala;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.enums.EstadoCola;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoRonda;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import com.sandoval.clubbeat.entity.enums.ResultadoReproduccion;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import com.sandoval.clubbeat.repository.CancionRepository;
import com.sandoval.clubbeat.repository.ColaMusicalRepository;
import com.sandoval.clubbeat.repository.DesempateRondaRepository;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
import com.sandoval.clubbeat.repository.DjSalaRepository;
import com.sandoval.clubbeat.repository.HistorialReproduccionRepository;
import com.sandoval.clubbeat.repository.MembresiaRepository;
import com.sandoval.clubbeat.repository.PropuestaRepository;
import com.sandoval.clubbeat.repository.SalaRepository;
import com.sandoval.clubbeat.repository.SesionMusicalRepository;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SesionControllerTests {

    private static final String CORREO_DEMO = "demo@clubbeat.local";
    private static final String CLAVE_DEMO = "ClubBeat2026";
    private static final String CLAVE = "ClaveSegura2026";
    private static final String ALFABETO_CODIGO = "[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{6}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DiscotecaRepository discotecas;

    @Autowired
    private SalaRepository salas;

    @Autowired
    private MembresiaRepository membresias;

    @Autowired
    private DjSalaRepository djSalas;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private SesionMusicalRepository sesiones;

    @Autowired
    private CancionRepository canciones;

    @Autowired
    private PropuestaRepository propuestas;

    @Autowired
    private ColaMusicalRepository colas;

    @Autowired
    private HistorialReproduccionRepository historial;

    @Autowired
    private DesempateRondaRepository desempates;

    // ---- Alta y detalle ----

    @Test
    void crearSesionValidaDatosYDevuelveElDetalleDelLegado() throws Exception {
        DjSalaInfo dj = djConSala();
        String nombre = "  Noche " + sufijo() + "  ";
        String tokenDj = dj.dj().token();

        MvcResult creada = crearSesion(tokenDj, dj.idSala(), nombre)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/sesiones/")))
                .andExpect(jsonPath("$.idSesion").isNumber())
                .andReturn();
        int idSesion = idDe(creada, "$.idSesion");

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.idSesion").value(idSesion))
                .andExpect(jsonPath("$.sesion.nombre").value(nombre.trim()))
                .andExpect(jsonPath("$.sesion.estado").value("PROGRAMADA"))
                .andExpect(jsonPath("$.sesion.idDiscoteca").value(dj.idDiscoteca()))
                .andExpect(jsonPath("$.sesion.discoteca").value("ClubBeat Demo"))
                .andExpect(jsonPath("$.sesion.idSala").value(dj.idSala()))
                .andExpect(jsonPath("$.sesion.sala").value("Sala Principal"))
                .andExpect(jsonPath("$.sesion.inicioProgramado").isString())
                .andExpect(jsonPath("$.sesion.fechaInicioReal").isEmpty())
                .andExpect(jsonPath("$.sesion.fechaFinReal").isEmpty())
                .andExpect(jsonPath("$.sesion.expiracionCodigo").isEmpty())
                .andExpect(jsonPath("$.sesion.dj").value(dj.dj().nombre()))
                .andExpect(jsonPath("$.sesion.participantesActivos").value(0))
                .andExpect(jsonPath("$.sesion.propuestasAbiertas").value(0))
                .andExpect(jsonPath("$.sesion.enCola").value(0))
                .andExpect(jsonPath("$.miParticipacion").isEmpty());

        mockMvc.perform(get("/api/sesiones/{id}", 999_999)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));
    }

    @Test
    void crearSesionRechazaNombreSalaYDjInvalidos() throws Exception {
        DjSalaInfo dj = djConSala();
        String tokenDj = dj.dj().token();

        crearSesion(tokenDj, dj.idSala(), "   ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52029"));

        crearSesion(tokenDj, dj.idSala(), "x".repeat(151))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52029"));

        crearSesion(tokenDj, 999_999, "Sala inexistente")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));

        Sala inactiva = nuevaSala(discotecaDemo(), "Inactiva " + sufijo(), false);
        crearSesion(tokenDj, inactiva.getIdSala(), "Sala inactiva")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        Discoteca cerrada = nuevaDiscoteca(false);
        Sala salaDeCerrada = nuevaSala(cerrada, "Sala cerrada " + sufijo(), true);
        crearSesion(tokenDj, salaDeCerrada.getIdSala(), "Discoteca inactiva")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));

        Registro sinAsignacion = registrar();
        crearMembresiaDj(sinAsignacion, dj.idDiscoteca());
        crearSesion(sinAsignacion.token(), dj.idSala(), "Sin asignación")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52030"));

        Registro asistente = registrar();
        crearSesion(asistente.token(), dj.idSala(), "Sin membresía")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52027"));

        mockMvc.perform(post("/api/sesiones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idSala":%d,"nombre":"Sin token"}
                                """.formatted(dj.idSala())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("no_autorizado"));
    }

    // ---- Abrir y regenerar ----

    @Test
    void abrirActivaLaSesionYProtegeLaSalaOcupada() throws Exception {
        DjSalaInfo dj = djConSala();
        int primera = idSesionCreada(dj, "Primera " + sufijo());
        int segunda = idSesionCreada(dj, "Segunda " + sufijo());

        SesionAbierta abierta = abrir(dj.dj().token(), primera);
        assertTrue(abierta.codigo().matches(ALFABETO_CODIGO));
        assertTrue(abierta.expira().isAfter(Instant.now().minusSeconds(1)));

        mockMvc.perform(get("/api/sesiones/{id}", primera)
                        .header("Authorization", "Bearer " + dj.dj().token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.sesion.fechaInicioReal").isString())
                .andExpect(jsonPath("$.sesion.expiracionCodigo").isString());

        mockMvc.perform(post("/api/sesiones/{id}/abrir", primera)
                        .header("Authorization", "Bearer " + dj.dj().token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        mockMvc.perform(post("/api/sesiones/{id}/abrir", segunda)
                        .header("Authorization", "Bearer " + dj.dj().token()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52026"));

        mockMvc.perform(post("/api/sesiones/{id}/abrir", 999_999)
                        .header("Authorization", "Bearer " + dj.dj().token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));

        Registro intruso = registrar();
        mockMvc.perform(post("/api/sesiones/{id}/abrir", primera)
                        .header("Authorization", "Bearer " + intruso.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        mockMvc.perform(post("/api/sesiones/{id}/abrir", primera)
                        .header("Authorization", "Bearer " + tokenDemo()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        SesionAbierta regenerada = regenerar(dj.dj().token(), primera);
        assertTrue(regenerada.codigo().matches(ALFABETO_CODIGO));

        mockMvc.perform(post("/api/sesiones/{id}/codigo", segunda)
                        .header("Authorization", "Bearer " + dj.dj().token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        mockMvc.perform(post("/api/sesiones/{id}/codigo", 999_999)
                        .header("Authorization", "Bearer " + dj.dj().token()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));
    }

    // ---- Pausa y reanudación ----

    @Test
    void pausarYReanudarExigenEstadoYCodigoVigente() throws Exception {
        DjSalaInfo dj = djConSala();
        int idSesion = idSesionCreada(dj, "Pausa " + sufijo());
        SesionAbierta sesion = abrir(dj.dj().token(), idSesion);
        String tokenDj = dj.dj().token();

        pausar(tokenDj, idSesion);
        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.estado").value("PAUSADA"));

        mockMvc.perform(post("/api/sesiones/{id}/pausar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        Registro asistente = registrar();
        ingresar(asistente.token(), sesion.codigo())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52024"));

        mockMvc.perform(post("/api/sesiones/{id}/reanudar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.estado").value("ACTIVA"));

        mockMvc.perform(post("/api/sesiones/{id}/reanudar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        pausar(tokenDj, idSesion);
        SesionMusical entidad = sesiones.findById(idSesion).orElseThrow();
        entidad.setExpiracionCodigoAcceso(Instant.now().minusSeconds(60));
        sesiones.saveAndFlush(entidad);

        mockMvc.perform(post("/api/sesiones/{id}/reanudar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52023"));

        SesionAbierta nuevo = regenerar(tokenDj, idSesion);
        assertTrue(nuevo.codigo().matches(ALFABETO_CODIGO));
        mockMvc.perform(post("/api/sesiones/{id}/reanudar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNoContent());
    }

    // ---- Cancelar ----

    @Test
    void cancelarSoloAplicaASesionesProgramadas() throws Exception {
        DjSalaInfo dj = djConSala();
        String tokenDj = dj.dj().token();
        int idSesion = idSesionCreada(dj, "Cancelar " + sufijo());

        mockMvc.perform(post("/api/sesiones/{id}/cancelar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.estado").value("CANCELADA"))
                .andExpect(jsonPath("$.sesion.fechaInicioReal").isEmpty())
                .andExpect(jsonPath("$.sesion.fechaFinReal").isEmpty())
                .andExpect(jsonPath("$.sesion.expiracionCodigo").isEmpty());

        mockMvc.perform(post("/api/sesiones/{id}/cancelar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));
        mockMvc.perform(post("/api/sesiones/{id}/abrir", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));
        mockMvc.perform(post("/api/sesiones/{id}/cerrar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        int programada = idSesionCreada(dj, "Cerrar programada " + sufijo());
        mockMvc.perform(post("/api/sesiones/{id}/cerrar", programada)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));
        mockMvc.perform(post("/api/sesiones/{id}/pausar", programada)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));
        mockMvc.perform(post("/api/sesiones/{id}/reanudar", programada)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        mockMvc.perform(post("/api/sesiones/{id}/cancelar", 999_999)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));
    }

    // ---- Ingreso y salida ----

    @Test
    void ingresoEsIdempotenteNormalizaYReactivaAlRetirado() throws Exception {
        DjSalaInfo dj = djConSala();
        String nombreSesion = "Ingreso " + sufijo();
        int idSesion = idSesionCreada(dj, nombreSesion);
        SesionAbierta sesion = abrir(dj.dj().token(), idSesion);
        Registro asistente = registrar();

        mockMvc.perform(post("/api/sesiones/ingresar")
                        .header("Authorization", "Bearer " + asistente.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("codigo_requerido"));

        ingresar(asistente.token(), "ZZZZZZ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52023"));

        String normalizado = sesion.codigo().toLowerCase(java.util.Locale.ROOT)
                .substring(0, 3) + "-" + sesion.codigo().toLowerCase(java.util.Locale.ROOT)
                .substring(3);

        MvcResult primerIngreso = ingresar(asistente.token(), normalizado)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSesion").value(idSesion))
                .andExpect(jsonPath("$.nombreSesion").value(nombreSesion))
                .andExpect(jsonPath("$.esReingreso").value(false))
                .andReturn();
        int idParticipacion = idDe(primerIngreso, "$.idParticipacion");

        MvcResult segundoIngreso = ingresar(asistente.token(), sesion.codigo())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idParticipacion").value(idParticipacion))
                .andExpect(jsonPath("$.esReingreso").value(false))
                .andReturn();
        assertEquals(idParticipacion, idDe(segundoIngreso, "$.idParticipacion"));

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.participantesActivos").value(1))
                .andExpect(jsonPath("$.miParticipacion.idParticipacion").value(idParticipacion))
                .andExpect(jsonPath("$.miParticipacion.estado").value("ACTIVA"));

        Registro intruso = registrar();
        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + intruso.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        mockMvc.perform(delete("/api/sesiones/{id}/participacion", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        ingresar(asistente.token(), sesion.codigo())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idParticipacion").value(idParticipacion))
                .andExpect(jsonPath("$.esReingreso").value(true));

        mockMvc.perform(delete("/api/sesiones/{id}/participacion", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/sesiones/{id}/participacion", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52028"));

        mockMvc.perform(post("/api/sesiones/ingresar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"%s"}
                                """.formatted(sesion.codigo())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void participantesYBloqueoRespetanLosPermisosDelLegado() throws Exception {
        DjSalaInfo dj = djConSala();
        int idSesion = idSesionCreada(dj, "Participantes " + sufijo());
        SesionAbierta sesion = abrir(dj.dj().token(), idSesion);
        Registro asistente = registrar();
        int idParticipacion = idDe(ingresar(asistente.token(), sesion.codigo())
                .andExpect(status().isOk())
                .andReturn(), "$.idParticipacion");
        String tokenDj = dj.dj().token();

        mockMvc.perform(get("/api/sesiones/{id}/participantes", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].idParticipacion").value(idParticipacion))
                .andExpect(jsonPath("$[0].idUsuario").value(asistente.idUsuario()))
                .andExpect(jsonPath("$[0].nombre").value(asistente.nombre()))
                .andExpect(jsonPath("$[0].estado").value("ACTIVA"));

        mockMvc.perform(get("/api/sesiones/{id}/participantes", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/sesiones/{id}/participantes", idSesion)
                        .header("Authorization", "Bearer " + tokenDemo()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        Registro intruso = registrar();
        mockMvc.perform(get("/api/sesiones/{id}/participantes", idSesion)
                        .header("Authorization", "Bearer " + intruso.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        mockMvc.perform(post("/api/sesiones/{id}/participantes/{p}/bloquear",
                        idSesion, idParticipacion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        mockMvc.perform(post("/api/sesiones/{id}/participantes/{p}/bloquear",
                        idSesion, idParticipacion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/sesiones/{id}/participantes", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("BLOQUEADA"))
                .andExpect(jsonPath("$[0].fechaSalida").isString());

        ingresar(asistente.token(), sesion.codigo())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52025"));

        mockMvc.perform(delete("/api/sesiones/{id}/participacion", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52028"));

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.miParticipacion.estado").value("BLOQUEADA"));

        mockMvc.perform(post("/api/sesiones/{id}/participantes/{p}/bloquear",
                        idSesion, 999_999)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52028"));

        mockMvc.perform(post("/api/sesiones/{id}/participantes/{p}/bloquear",
                        999_999, idParticipacion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        mockMvc.perform(get("/api/sesiones/{id}/participantes", 999_999)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));
    }

    // ---- Cierre atómico ----

    @Test
    void cerrarLimpiaReproduccionColaPropuestasDesempateYParticipaciones() throws Exception {
        DjSalaInfo dj = djConSala();
        int idSesion = idSesionCreada(dj, "Cierre " + sufijo());
        SesionAbierta sesion = abrir(dj.dj().token(), idSesion);
        String tokenDj = dj.dj().token();

        Registro activo = registrar();
        int idParticipacionActiva = idDe(ingresar(activo.token(), sesion.codigo())
                .andExpect(status().isOk())
                .andReturn(), "$.idParticipacion");
        Registro bloqueado = registrar();
        int idParticipacionBloqueada = idDe(ingresar(bloqueado.token(), sesion.codigo())
                .andExpect(status().isOk())
                .andReturn(), "$.idParticipacion");
        mockMvc.perform(post("/api/sesiones/{id}/participantes/{p}/bloquear",
                        idSesion, idParticipacionBloqueada)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNoContent());

        SesionMusical entidad = sesiones.findById(idSesion).orElseThrow();
        int idMembresiaDj = entidad.getIdMembresiaDj();
        int idDiscoteca = entidad.getIdDiscoteca();

        Cancion cancionUno = cancion("Tema uno " + sufijo());
        Cancion cancionDos = cancion("Tema dos " + sufijo());
        Propuesta sonando = propuesta(idSesion, idParticipacionActiva, cancionUno,
                EstadoPropuesta.REPRODUCIENDOSE, EstadoVotacion.CERRADA);
        Propuesta pendiente = propuesta(idSesion, idParticipacionActiva, cancionDos,
                EstadoPropuesta.PENDIENTE, EstadoVotacion.CERRADA);

        ColaMusical colaSonando = cola(idSesion, sonando.getIdPropuesta(), 1,
                EstadoCola.REPRODUCIENDO);
        ColaMusical colaEspera = cola(idSesion, pendiente.getIdPropuesta(), 2,
                EstadoCola.EN_ESPERA);

        HistorialReproduccion reproduccion = new HistorialReproduccion();
        reproduccion.setIdCola(colaSonando.getIdCola());
        reproduccion.setIdSesion(idSesion);
        reproduccion.setIdDiscoteca(idDiscoteca);
        reproduccion.setIdMembresiaDj(idMembresiaDj);
        reproduccion.setFechaInicio(Instant.now().minusSeconds(30));
        reproduccion.setResultado(ResultadoReproduccion.EN_CURSO);
        historial.saveAndFlush(reproduccion);

        DesempateRonda ronda = new DesempateRonda();
        ronda.setSesion(entidad);
        ronda.setMembresiaDj(membresias.findById(idMembresiaDj).orElseThrow());
        ronda.setEstado(EstadoRonda.ABIERTA);
        ronda.setFechaApertura(Instant.now().minusSeconds(10));
        ronda.setFechaCierrePrevista(Instant.now().plusSeconds(80));
        desempates.saveAndFlush(ronda);

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.participantesActivos").value(1))
                .andExpect(jsonPath("$.sesion.propuestasAbiertas").value(1))
                .andExpect(jsonPath("$.sesion.enCola").value(1));

        mockMvc.perform(post("/api/sesiones/{id}/cerrar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.estado").value("FINALIZADA"))
                .andExpect(jsonPath("$.sesion.fechaFinReal").isString())
                .andExpect(jsonPath("$.sesion.expiracionCodigo").isEmpty())
                .andExpect(jsonPath("$.sesion.participantesActivos").value(0))
                .andExpect(jsonPath("$.sesion.propuestasAbiertas").value(0))
                .andExpect(jsonPath("$.sesion.enCola").value(0));

        List<Map<String, Object>> participantes = JsonPath.read(
                mockMvc.perform(get("/api/sesiones/{id}/participantes", idSesion)
                                .header("Authorization", "Bearer " + tokenDj))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$", hasSize(2)))
                        .andReturn().getResponse().getContentAsString(), "$");

        assertEquals("RETIRADA", estadoDe(participantes, idParticipacionActiva));
        assertNotNull(fechaSalidaDe(participantes, idParticipacionActiva));
        assertEquals("BLOQUEADA", estadoDe(participantes, idParticipacionBloqueada));

        HistorialReproduccion reproduccionCerrada = historial
                .findById(reproduccion.getIdReproduccion()).orElseThrow();
        assertEquals(ResultadoReproduccion.COMPLETADA, reproduccionCerrada.getResultado());
        assertNotNull(reproduccionCerrada.getFechaFin());

        assertEquals(EstadoCola.REPRODUCIDA,
                colas.findById(colaSonando.getIdCola()).orElseThrow().getEstado());
        assertEquals(EstadoCola.RETIRADA,
                colas.findById(colaEspera.getIdCola()).orElseThrow().getEstado());

        Propuesta sonandoCerrada = propuestas.findById(sonando.getIdPropuesta()).orElseThrow();
        assertEquals(EstadoPropuesta.REPRODUCIDA, sonandoCerrada.getEstado());
        assertEquals(EstadoVotacion.CERRADA, sonandoCerrada.getEstadoVotacion());
        Propuesta pendienteCerrada = propuestas.findById(pendiente.getIdPropuesta()).orElseThrow();
        assertEquals(EstadoPropuesta.CERRADA, pendienteCerrada.getEstado());
        assertEquals(EstadoVotacion.CERRADA, pendienteCerrada.getEstadoVotacion());

        DesempateRonda rondaCerrada = desempates.findById(ronda.getIdRonda()).orElseThrow();
        assertEquals(EstadoRonda.CERRADA, rondaCerrada.getEstado());
        assertNotNull(rondaCerrada.getFechaCierre());

        ingresar(activo.token(), sesion.codigo())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52023"));

        mockMvc.perform(post("/api/sesiones/{id}/cerrar", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        mockMvc.perform(get("/api/sesiones/{id}", idSesion)
                        .header("Authorization", "Bearer " + activo.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));
    }

    // ---- Liberación administrativa ----

    @Test
    void liberarEsSoloParaAdministracionYRespetaLasFechas() throws Exception {
        DjSalaInfo dj = djConSala();
        String tokenDj = dj.dj().token();
        String tokenAdmin = tokenDemo();

        int activa = idSesionCreada(dj, "Liberar activa " + sufijo());
        SesionAbierta sesion = abrir(tokenDj, activa);
        Registro asistente = registrar();
        ingresar(asistente.token(), sesion.codigo()).andExpect(status().isOk());

        mockMvc.perform(post("/api/sesiones/{id}/liberar", activa)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        mockMvc.perform(post("/api/sesiones/{id}/liberar", activa)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/sesiones/{id}", activa)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.estado").value("CANCELADA"))
                .andExpect(jsonPath("$.sesion.fechaFinReal").isString())
                .andExpect(jsonPath("$.sesion.expiracionCodigo").isEmpty());

        mockMvc.perform(get("/api/sesiones/{id}/participantes", activa)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estado").value("RETIRADA"));

        mockMvc.perform(post("/api/sesiones/{id}/liberar", activa)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52022"));

        int programada = idSesionCreada(dj, "Liberar programada " + sufijo());
        mockMvc.perform(post("/api/sesiones/{id}/liberar", programada)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/sesiones/{id}", programada)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sesion.estado").value("CANCELADA"))
                .andExpect(jsonPath("$.sesion.fechaInicioReal").isEmpty())
                .andExpect(jsonPath("$.sesion.fechaFinReal").isEmpty());

        mockMvc.perform(post("/api/sesiones/{id}/liberar", 999_999)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52020"));
    }

    @Test
    void laSesionInvalidaSeRechazaAntesDeBuscarElCodigo() throws Exception {
        DjSalaInfo dj = djConSala();
        String tokenDj = dj.dj().token();

        mockMvc.perform(post("/api/sesiones")
                        .header("Authorization", "Bearer " + tokenDj)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idSala":%d}
                                """.formatted(dj.idSala())))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("sql_52029"));
    }

    // ---- Utilidades ----

    private ResultActions crearSesion(String token, int idSala, String nombre) throws Exception {
        return mockMvc.perform(post("/api/sesiones")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"idSala":%d,"nombre":"%s"}
                        """.formatted(idSala, nombre)));
    }

    private int idSesionCreada(DjSalaInfo dj, String nombre) throws Exception {
        MvcResult resultado = crearSesion(dj.dj().token(), dj.idSala(), nombre)
                .andExpect(status().isCreated())
                .andReturn();
        return idDe(resultado, "$.idSesion");
    }

    private SesionAbierta abrir(String token, int idSesion) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/sesiones/{id}/abrir", idSesion)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").isString())
                .andExpect(jsonPath("$.expira").isString())
                .andReturn();

        String cuerpo = resultado.getResponse().getContentAsString();
        return new SesionAbierta(
                JsonPath.read(cuerpo, "$.codigo"),
                Instant.parse(JsonPath.read(cuerpo, "$.expira")));
    }

    private SesionAbierta regenerar(String token, int idSesion) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/sesiones/{id}/codigo", idSesion)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").isString())
                .andExpect(jsonPath("$.expira").isString())
                .andReturn();

        String cuerpo = resultado.getResponse().getContentAsString();
        return new SesionAbierta(
                JsonPath.read(cuerpo, "$.codigo"),
                Instant.parse(JsonPath.read(cuerpo, "$.expira")));
    }

    private void pausar(String token, int idSesion) throws Exception {
        mockMvc.perform(post("/api/sesiones/{id}/pausar", idSesion)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());
    }

    private ResultActions ingresar(String token, String codigo) throws Exception {
        return mockMvc.perform(post("/api/sesiones/ingresar")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"codigo":"%s"}
                        """.formatted(codigo)));
    }

    private DjSalaInfo djConSala() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        int idSala = idSalaPrincipal(idDiscoteca);
        Registro dj = registrar();
        asignarMiembro(tokenDemo(), idDiscoteca, dj.correo(), "DJ", List.of(idSala))
                .andExpect(status().isOk());
        return new DjSalaInfo(dj, idSala, idDiscoteca);
    }

    private void crearMembresiaDj(Registro usuario, int idDiscoteca) {
        Membresia membresia = new Membresia();
        membresia.setUsuario(usuarios.findById(usuario.idUsuario()).orElseThrow());
        membresia.setDiscoteca(discotecas.findById(idDiscoteca).orElseThrow());
        membresia.setRol(RolMembresia.DJ);
        membresia.setActiva(true);
        membresia.setFechaAsignacion(Instant.now());
        membresias.saveAndFlush(membresia);
    }

    private ResultActions asignarMiembro(String token, int idDiscoteca, String correo,
            String rol, List<Integer> idsSalas) throws Exception {

        String salasJson = idsSalas.stream()
                .map(String::valueOf)
                .reduce((a, b) -> a + "," + b)
                .orElse("");

        return mockMvc.perform(post("/api/discotecas/{id}/miembros", idDiscoteca)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"correo":"%s","rol":"%s","idsSalas":[%s]}
                        """.formatted(correo, rol, salasJson)));
    }

    private int idDiscotecaDemo() {
        return discotecas.findByActivaTrueOrderByNombreAsc().stream()
                .filter(discoteca -> "ClubBeat Demo".equals(discoteca.getNombre()))
                .findFirst()
                .orElseThrow()
                .getIdDiscoteca();
    }

    private Discoteca discotecaDemo() {
        return discotecas.findById(idDiscotecaDemo()).orElseThrow();
    }

    private int idSalaPrincipal(int idDiscoteca) {
        return salas.findByDiscoteca_IdDiscotecaOrderByNombreAsc(idDiscoteca).stream()
                .filter(sala -> "Sala Principal".equals(sala.getNombre()))
                .findFirst()
                .orElseThrow()
                .getIdSala();
    }

    private Discoteca nuevaDiscoteca(boolean activa) {
        Discoteca discoteca = new Discoteca();
        discoteca.setNombre("Otra " + sufijo());
        discoteca.setDireccion("Calle " + sufijo());
        discoteca.setActiva(activa);
        discoteca.setFechaRegistro(Instant.now());
        return discotecas.saveAndFlush(discoteca);
    }

    private Sala nuevaSala(Discoteca discoteca, String nombre, boolean activa) {
        Sala sala = new Sala();
        sala.setDiscoteca(discoteca);
        sala.setNombre(nombre);
        sala.setActiva(activa);
        return salas.saveAndFlush(sala);
    }

    private Cancion cancion(String titulo) {
        Cancion cancion = new Cancion();
        cancion.setTitulo(titulo);
        cancion.setArtista("Artista " + sufijo());
        cancion.setVersion("Original");
        cancion.setActiva(true);
        return canciones.saveAndFlush(cancion);
    }

    private Propuesta propuesta(int idSesion, int idParticipacion, Cancion cancion,
            EstadoPropuesta estado, EstadoVotacion votacion) {
        Propuesta propuesta = new Propuesta();
        propuesta.setIdSesion(idSesion);
        propuesta.setIdParticipacion(idParticipacion);
        propuesta.setCancion(cancion);
        propuesta.setEstado(estado);
        propuesta.setEstadoVotacion(votacion);
        propuesta.setFechaPropuesta(Instant.now());
        return propuestas.saveAndFlush(propuesta);
    }

    private ColaMusical cola(int idSesion, int idPropuesta, int orden, EstadoCola estado) {
        ColaMusical cola = new ColaMusical();
        cola.setIdSesion(idSesion);
        cola.setIdPropuesta(idPropuesta);
        cola.setOrden(orden);
        cola.setEstado(estado);
        cola.setFechaIncorporacion(Instant.now());
        return colas.saveAndFlush(cola);
    }

    private String tokenDemo() throws Exception {
        return token(CORREO_DEMO, CLAVE_DEMO);
    }

    private String token(String correo, String clave) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s","contrasena":"%s"}
                                """.formatted(correo, clave)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
    }

    private Registro registrar() throws Exception {
        String sufijo = sufijo();
        String correo = "usuario." + sufijo + "@clubbeat.local";
        String nombre = "DJ " + sufijo;

        MvcResult resultado = mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s","correo":"%s","contrasena":"%s"}
                                """.formatted(nombre, correo, CLAVE)))
                .andExpect(status().isCreated())
                .andReturn();

        String cuerpo = resultado.getResponse().getContentAsString();
        return new Registro(
                JsonPath.read(cuerpo, "$.usuario.idUsuario"),
                correo,
                JsonPath.read(cuerpo, "$.token"),
                nombre);
    }

    private static int idDe(MvcResult resultado, String ruta) throws Exception {
        return JsonPath.read(resultado.getResponse().getContentAsString(), ruta);
    }

    private static String estadoDe(List<Map<String, Object>> filas, int idParticipacion) {
        return filas.stream()
                .filter(fila -> ((Number) fila.get("idParticipacion")).intValue() == idParticipacion)
                .map(fila -> (String) fila.get("estado"))
                .findFirst()
                .orElseThrow();
    }

    private static Object fechaSalidaDe(List<Map<String, Object>> filas, int idParticipacion) {
        return filas.stream()
                .filter(fila -> ((Number) fila.get("idParticipacion")).intValue() == idParticipacion)
                .map(fila -> fila.get("fechaSalida"))
                .findFirst()
                .orElseThrow();
    }

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private record Registro(int idUsuario, String correo, String token, String nombre) {
    }

    private record DjSalaInfo(Registro dj, int idSala, int idDiscoteca) {
    }

    private record SesionAbierta(String codigo, Instant expira) {
    }
}
