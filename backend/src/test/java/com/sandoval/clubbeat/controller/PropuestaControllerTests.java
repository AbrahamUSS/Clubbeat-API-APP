package com.sandoval.clubbeat.controller;

import com.jayway.jsonpath.JsonPath;
import com.sandoval.clubbeat.entity.ColaMusical;
import com.sandoval.clubbeat.entity.ConfiguracionPropuesta;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.entity.HistorialReproduccion;
import com.sandoval.clubbeat.entity.Propuesta;
import com.sandoval.clubbeat.entity.enums.EstadoCola;
import com.sandoval.clubbeat.entity.enums.EstadoPropuesta;
import com.sandoval.clubbeat.entity.enums.EstadoVotacion;
import com.sandoval.clubbeat.entity.enums.ResultadoReproduccion;
import com.sandoval.clubbeat.repository.ColaMusicalRepository;
import com.sandoval.clubbeat.repository.ConfiguracionPropuestaRepository;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
import com.sandoval.clubbeat.repository.HistorialDecisionDjRepository;
import com.sandoval.clubbeat.repository.HistorialReproduccionRepository;
import com.sandoval.clubbeat.repository.PropuestaRepository;
import com.sandoval.clubbeat.repository.SalaRepository;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PropuestaControllerTests {

    private static final String CORREO_DEMO = "demo@clubbeat.local";
    private static final String CLAVE_DEMO = "ClubBeat2026";
    private static final String CLAVE = "ClaveSegura2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DiscotecaRepository discotecas;

    @Autowired
    private SalaRepository salas;

    @Autowired
    private ConfiguracionPropuestaRepository configuracion;

    @Autowired
    private PropuestaRepository propuestas;

    @Autowired
    private ColaMusicalRepository colas;

    @Autowired
    private HistorialReproduccionRepository reproducciones;

    @Autowired
    private HistorialDecisionDjRepository decisiones;

    @Test
    void unAsistenteProponeVotaYElDjEncolaConAuditoria() throws Exception {
        Contexto c = prepararSesion();

        int idC1 = crearCancion(c.asistenteA().token(), "La Tortura " + sufijo(), "Shakira");
        int idC2 = crearCancion(c.asistenteA().token(), "Gasolina " + sufijo(), "Daddy Yankee");
        int idC3 = crearCancion(c.asistenteA().token(), "Procura " + sufijo(), "Chichi Peralta");
        int idC4 = crearCancion(c.asistenteB().token(), "Sin Pijama " + sufijo(), "Becky G");

        MvcResult propuesta1 = proponer(c.asistenteA().token(), c.idSesion(), idC1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idPropuesta").isNumber())
                .andExpect(jsonPath("$.idParticipacion").isNumber())
                .andReturn();
        int idP1 = JsonPath.read(propuesta1.getResponse().getContentAsString(), "$.idPropuesta");

        proponer(c.asistenteB().token(), c.idSesion(), idC1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52101"));

        proponer(c.asistenteA().token(), c.idSesion(), idC2)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.codigo").value("sql_52103"));

        proponer(c.intruso().token(), c.idSesion(), idC1)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52106"));

        configurarIntervalo(0);
        int idP2 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC2)
                .andExpect(status().isCreated()));
        int idP3 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC3)
                .andExpect(status().isCreated()));
        proponer(c.asistenteA().token(), c.idSesion(), idC4)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52102"));

        votar(c.asistenteA().token(), c.idSesion(), idP1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_51006"));

        decidir(c.dj().token(), c.idSesion(), idP1, "APROBAR", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));

        votar(c.asistenteA().token(), c.idSesion(), idP1).andExpect(status().isNoContent());
        votar(c.asistenteA().token(), c.idSesion(), idP1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_51007"));
        votar(c.asistenteB().token(), c.idSesion(), idP1).andExpect(status().isNoContent());
        votar(c.intruso().token(), c.idSesion(), idP1)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        MvcResult ranking = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/sesiones/{id}/propuestas", c.idSesion())
                        .header("Authorization", "Bearer " + c.asistenteA().token()))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> filas = JsonPath.read(
                ranking.getResponse().getContentAsString(), "$.propuestas");
        Map<String, Object> filaP1 = fila(filas, idP1);
        assertEquals(2, ((Number) filaP1.get("totalVotos")).intValue());
        assertEquals(1, ((Number) filaP1.get("puesto")).intValue());
        assertEquals("ABIERTA", filaP1.get("estadoVotacion"));
        assertFalse((Boolean) filaP1.get("empate"));
        List<Integer> misVotos = JsonPath.read(
                ranking.getResponse().getContentAsString(), "$.misVotos");
        assertTrue(misVotos.contains(idP1));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/sesiones/{id}/propuestas", c.idSesion())
                        .header("Authorization", "Bearer " + c.intruso().token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        decidir(c.dj().token(), c.idSesion(), idP2, "POSPONER", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("motivo_requerido"));
        decidir(c.dj().token(), c.idSesion(), idP2, "POSPONER", "El público pidió otra")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("POSPUESTA"));
        decidir(c.dj().token(), c.idSesion(), idP2, "APROBAR", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));
        decidir(c.dj().token(), c.idSesion(), idP2, "ENCOLAR", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_COLA"));
        decidir(c.dj().token(), c.idSesion(), idP2, "INICIAR", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("REPRODUCIENDOSE"));

        EstadoPropuesta enReproduccion = propuestas.findById(idP2).orElseThrow().getEstado();
        assertEquals(EstadoPropuesta.REPRODUCIENDOSE, enReproduccion);
        ColaMusical enCola = colas.findByIdPropuesta(idP2).orElseThrow();
        assertEquals(EstadoCola.REPRODUCIENDO, enCola.getEstado());
        assertEquals(1, enCola.getOrden());

        decidir(c.dj().token(), c.idSesion(), idP2, "OMITIR", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("motivo_requerido"));
        decidir(c.dj().token(), c.idSesion(), idP2, "OMITIR", "Falló el audio")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("OMITIDA"));

        decidir(c.dj().token(), c.idSesion(), idP1, "INICIAR", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_51009"));
        decidir(c.dj().token(), c.idSesion(), idP1, "BAILAR", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("accion_invalida"));
        decidir(c.asistenteA().token(), c.idSesion(), idP1, "APROBAR", null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_51008"));

        MvcResult historial = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/sesiones/{id}/decisiones", c.idSesion())
                        .header("Authorization", "Bearer " + c.dj().token()))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> auditoria = JsonPath.read(
                historial.getResponse().getContentAsString(), "$");
        assertEquals(6, auditoria.size());
        Map<String, Object> omitida = auditoria.stream()
                .filter(fila -> "OMITIR".equals(fila.get("accion")))
                .findFirst()
                .orElseThrow();
        assertEquals("Falló el audio", omitida.get("motivo"));
        assertEquals("REPRODUCIENDOSE", omitida.get("estadoAnterior"));
        assertEquals("OMITIDA", omitida.get("estadoNuevo"));
        assertEquals(c.dj().nombre(), omitida.get("dj"));
        assertEquals(6, decisiones.findByIdSesionOrderByFechaDecisionDescIdDecisionDesc(
                c.idSesion()).size());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/sesiones/{id}/decisiones", c.idSesion())
                        .header("Authorization", "Bearer " + c.asistenteA().token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        ColaMusical colaOmitida = colas.findByIdPropuesta(idP2).orElseThrow();
        assertEquals(EstadoCola.OMITIDA, colaOmitida.getEstado());
        HistorialReproduccion interrumpida = reproducciones
                .findByIdSesionOrderByFechaInicioDesc(c.idSesion()).get(0);
        assertEquals(ResultadoReproduccion.INTERRUMPIDA, interrumpida.getResultado());

        Propuesta p3 = propuestas.findById(idP3).orElseThrow();
        assertEquals(EstadoPropuesta.PENDIENTE, p3.getEstado());
        assertEquals(EstadoVotacion.CERRADA, p3.getEstadoVotacion());

        pausar(c.dj().token(), c.idSesion()).andExpect(status().isNoContent());
        int idC5 = crearCancion(c.asistenteA().token(), "Bailando " + sufijo(), "Enrique Iglesias");
        proponer(c.asistenteA().token(), c.idSesion(), idC5)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52100"));
        decidir(c.dj().token(), c.idSesion(), idP1, "RETIRAR", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_51002"));
    }

    @Test
    void unaSolaCancionSuenaALaVezYLaColaRespetaElOrden() throws Exception {
        Contexto c = prepararSesion();
        configurarIntervalo(0);

        int idC1 = crearCancion(c.asistenteA().token(), "Primera " + sufijo(), "Artista");
        int idC2 = crearCancion(c.asistenteA().token(), "Segunda " + sufijo(), "Artista");
        int idP1 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC1)
                .andExpect(status().isCreated()));
        int idP2 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC2)
                .andExpect(status().isCreated()));

        for (int id : List.of(idP1, idP2)) {
            decidir(c.dj().token(), c.idSesion(), id, "APROBAR", null)
                    .andExpect(status().isOk());
            decidir(c.dj().token(), c.idSesion(), id, "ENCOLAR", null)
                    .andExpect(status().isOk());
        }

        assertEquals(1, colas.findByIdPropuesta(idP1).orElseThrow().getOrden());
        assertEquals(2, colas.findByIdPropuesta(idP2).orElseThrow().getOrden());

        decidir(c.dj().token(), c.idSesion(), idP1, "INICIAR", null)
                .andExpect(status().isOk());
        decidir(c.dj().token(), c.idSesion(), idP2, "INICIAR", null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_51011"));

        decidir(c.dj().token(), c.idSesion(), idP1, "FINALIZAR", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("REPRODUCIDA"));
        decidir(c.dj().token(), c.idSesion(), idP2, "INICIAR", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("REPRODUCIENDOSE"));
        decidir(c.dj().token(), c.idSesion(), idP2, "OMITIR", "Se cortó")
                .andExpect(status().isOk());

        assertEquals(EstadoCola.REPRODUCIDA,
                colas.findByIdPropuesta(idP1).orElseThrow().getEstado());
        assertEquals(EstadoCola.OMITIDA,
                colas.findByIdPropuesta(idP2).orElseThrow().getEstado());

        List<HistorialReproduccion> historial = reproducciones
                .findByIdSesionOrderByFechaInicioDesc(c.idSesion());
        assertEquals(2, historial.size());
        assertTrue(historial.stream()
                .anyMatch(fila -> fila.getResultado() == ResultadoReproduccion.COMPLETADA));
        assertTrue(historial.stream()
                .anyMatch(fila -> fila.getResultado() == ResultadoReproduccion.INTERRUMPIDA));
    }

    private Contexto prepararSesion() throws Exception {
        String tokenAdmin = token(CORREO_DEMO, CLAVE_DEMO);
        Discoteca discoteca = discotecaDemo();
        int idSala = salas.findByDiscoteca_IdDiscotecaOrderByNombreAsc(
                        discoteca.getIdDiscoteca()).stream()
                .filter(sala -> "Sala Principal".equals(sala.getNombre()))
                .findFirst()
                .orElseThrow()
                .getIdSala();

        Registro dj = registrar("DJ Propuestas");
        asignarMiembro(tokenAdmin, discoteca.getIdDiscoteca(), dj.correo(), "DJ", List.of(idSala))
                .andExpect(status().isOk());
        String tokenDj = token(dj.correo(), CLAVE);

        MvcResult sesion = mockMvc.perform(post("/api/sesiones")
                        .header("Authorization", "Bearer " + tokenDj)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idSala":%d,"nombre":"Propuestas %s"}
                                """.formatted(idSala, sufijo())))
                .andExpect(status().isCreated())
                .andReturn();
        int idSesion = JsonPath.read(sesion.getResponse().getContentAsString(), "$.idSesion");

        MvcResult abierta = mockMvc.perform(post("/api/sesiones/{id}/abrir", idSesion)
                        .header("Authorization", "Bearer " + tokenDj))
                .andExpect(status().isOk())
                .andReturn();
        String codigo = JsonPath.read(abierta.getResponse().getContentAsString(), "$.codigo");

        Registro asistenteA = registrarConIngreso("Asistente A", codigo);
        Registro asistenteB = registrarConIngreso("Asistente B", codigo);
        Registro intruso = registrar("Intruso");

        return new Contexto(idSesion, new Registro(dj.idUsuario(), dj.correo(), tokenDj, dj.nombre()),
                asistenteA, asistenteB, intruso);
    }

    private Registro registrarConIngreso(String nombre, String codigo) throws Exception {
        Registro registro = registrar(nombre);
        mockMvc.perform(post("/api/sesiones/ingresar")
                        .header("Authorization", "Bearer " + registro.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"%s"}
                                """.formatted(codigo)))
                .andExpect(status().isOk());
        return registro;
    }

    private int crearCancion(String token, String titulo, String artista) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/canciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"%s","artista":"%s"}
                                """.formatted(titulo, artista)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.idCancion");
    }

    private ResultActions proponer(String token, int idSesion, int idCancion) throws Exception {
        return mockMvc.perform(post("/api/sesiones/{id}/propuestas", idSesion)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"idCancion":%d}
                        """.formatted(idCancion)));
    }

    private ResultActions votar(String token, int idSesion, int idPropuesta) throws Exception {
        return mockMvc.perform(post("/api/sesiones/{id}/propuestas/{p}/votos",
                idSesion, idPropuesta)
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions decidir(String token, int idSesion, int idPropuesta,
            String accion, String motivo) throws Exception {

        String cuerpo = motivo == null
                ? """
                        {"accion":"%s"}
                        """.formatted(accion)
                : """
                        {"accion":"%s","motivo":"%s"}
                        """.formatted(accion, motivo);

        return mockMvc.perform(post("/api/sesiones/{id}/propuestas/{p}/decision",
                idSesion, idPropuesta)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private ResultActions pausar(String token, int idSesion) throws Exception {
        return mockMvc.perform(post("/api/sesiones/{id}/pausar", idSesion)
                .header("Authorization", "Bearer " + token));
    }

    private void configurarIntervalo(int segundos) {
        ConfiguracionPropuesta fila = configuracion.findById((short) 1).orElseThrow();
        fila.setSegundosEntrePropuestas(segundos);
        configuracion.saveAndFlush(fila);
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

    private Discoteca discotecaDemo() {
        return discotecas.findByActivaTrueOrderByNombreAsc().stream()
                .filter(discoteca -> "ClubBeat Demo".equals(discoteca.getNombre()))
                .findFirst()
                .orElseThrow();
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

    private Registro registrar(String nombre) throws Exception {
        String sufijo = sufijo();
        String correo = "prop." + sufijo + "@clubbeat.local";

        MvcResult resultado = mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s %s","correo":"%s","contrasena":"%s"}
                                """.formatted(nombre, sufijo, correo, CLAVE)))
                .andExpect(status().isCreated())
                .andReturn();

        String cuerpo = resultado.getResponse().getContentAsString();
        return new Registro(
                JsonPath.read(cuerpo, "$.usuario.idUsuario"),
                correo,
                JsonPath.read(cuerpo, "$.token"),
                nombre + " " + sufijo);
    }

    private static int idDe(ResultActions acciones) throws Exception {
        MvcResult resultado = acciones.andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.idPropuesta");
    }

    private static Map<String, Object> fila(List<Map<String, Object>> filas, int idPropuesta) {
        return filas.stream()
                .filter(fila -> ((Number) fila.get("idPropuesta")).intValue() == idPropuesta)
                .findFirst()
                .orElseThrow();
    }

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private record Registro(int idUsuario, String correo, String token, String nombre) {
    }

    private record Contexto(int idSesion, Registro dj, Registro asistenteA, Registro asistenteB,
            Registro intruso) {
    }
}
