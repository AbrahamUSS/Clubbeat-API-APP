package com.sandoval.clubbeat.controller;

import com.jayway.jsonpath.JsonPath;
import com.sandoval.clubbeat.entity.ConfiguracionPropuesta;
import com.sandoval.clubbeat.entity.DesempateRonda;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.repository.ConfiguracionPropuestaRepository;
import com.sandoval.clubbeat.repository.DesempateRondaRepository;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
import com.sandoval.clubbeat.repository.SalaRepository;
import com.sandoval.clubbeat.service.DesempateService;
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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DesempateControllerTests {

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
    private DesempateRondaRepository rondas;

    @Autowired
    private DesempateService desempates;

    @Test
    void abreCongelaVotaYCierraConLaMasAntigua() throws Exception {
        Contexto c = prepararSesion();
        configurarIntervalo(0);

        int idC1 = crearCancion(c.asistenteA().token(), "Antigua " + sufijo(), "Artista Uno");
        int idC2 = crearCancion(c.asistenteB().token(), "Nueva " + sufijo(), "Artista Dos");
        int idP1 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC1)
                .andExpect(status().isCreated()));
        int idP2 = idDe(proponer(c.asistenteB().token(), c.idSesion(), idC2)
                .andExpect(status().isCreated()));

        decidir(c.dj().token(), c.idSesion(), idP1, "APROBAR", null)
                .andExpect(status().isOk());
        decidir(c.dj().token(), c.idSesion(), idP2, "APROBAR", null)
                .andExpect(status().isOk());
        votar(c.asistenteA().token(), c.idSesion(), idP1).andExpect(status().isNoContent());
        votar(c.asistenteB().token(), c.idSesion(), idP2).andExpect(status().isNoContent());

        MvcResult ranking = mockMvc.perform(get("/api/sesiones/{id}/propuestas", c.idSesion())
                        .header("Authorization", "Bearer " + c.dj().token()))
                .andExpect(status().isOk())
                .andReturn();
        List<Map<String, Object>> filas = JsonPath.read(
                ranking.getResponse().getContentAsString(), "$.propuestas");
        assertTrue((Boolean) fila(filas, idP1).get("empate"));
        assertTrue((Boolean) fila(filas, idP2).get("empate"));

        MvcResult apertura = abrir(c.dj().token(), c.idSesion(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idRonda").isNumber())
                .andExpect(jsonPath("$.fechaCierrePrevista").isNotEmpty())
                .andExpect(jsonPath("$.candidatas", hasSize(2)))
                .andReturn();
        int idRonda = JsonPath.read(apertura.getResponse().getContentAsString(), "$.idRonda");

        consultar(c.dj().token(), c.idSesion())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ronda.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.ronda.segundosRestantes").value(
                        org.hamcrest.Matchers.allOf(
                                org.hamcrest.Matchers.greaterThanOrEqualTo(80),
                                org.hamcrest.Matchers.lessThanOrEqualTo(90))))
                .andExpect(jsonPath("$.candidatas", hasSize(2)));

        // La votación normal de las candidatas queda congelada.
        votar(c.asistenteA().token(), c.idSesion(), idP1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_51006"));

        abrir(c.dj().token(), c.idSesion(), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52107"));
        abrir(c.asistenteA().token(), c.idSesion(), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        votarDesempate(c.asistenteA().token(), c.idSesion(), idRonda, idP1)
                .andExpect(status().isNoContent());
        votarDesempate(c.asistenteA().token(), c.idSesion(), idRonda, idP2)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52109"));
        votarDesempate(c.asistenteB().token(), c.idSesion(), idRonda, idP2)
                .andExpect(status().isNoContent());
        votarDesempate(c.asistenteB().token(), c.idSesion(), idRonda, 999999)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52110"));
        votarDesempate(c.intruso().token(), c.idSesion(), idRonda, idP1)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52106"));

        MvcResult consulta = consultar(c.asistenteA().token(), c.idSesion())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ronda.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.candidatas", hasSize(2)))
                .andReturn();
        List<Map<String, Object>> candidatas = JsonPath.read(
                consulta.getResponse().getContentAsString(), "$.candidatas");
        Map<String, Object> miVoto = candidatas.stream()
                .filter(fila -> Boolean.TRUE.equals(fila.get("miVoto")))
                .findFirst()
                .orElseThrow();
        assertEquals(idP1, ((Number) miVoto.get("idPropuesta")).intValue());

        consultar(c.intruso().token(), c.idSesion())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        cerrar(c.asistenteA().token(), c.idSesion(), idRonda)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        MvcResult cierre = cerrar(c.dj().token(), c.idSesion(), idRonda)
                .andExpect(status().isOk())
                .andReturn();
        List<Map<String, Object>> resultado = JsonPath.read(
                cierre.getResponse().getContentAsString(), "$");
        assertEquals(2, resultado.size());
        assertEquals(1, resultado.stream()
                .filter(fila -> Boolean.TRUE.equals(fila.get("ganadora")))
                .count());
        Map<String, Object> ganadora = resultado.stream()
                .filter(fila -> Boolean.TRUE.equals(fila.get("ganadora")))
                .findFirst()
                .orElseThrow();
        assertEquals(idP1, ((Number) ganadora.get("idPropuesta")).intValue());

        consultar(c.dj().token(), c.idSesion())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ronda.estado").value("CERRADA"))
                .andExpect(jsonPath("$.ronda.segundosRestantes").value(0))
                .andExpect(jsonPath("$.candidatas[?(@.ganadora == true)].idPropuesta")
                        .value(idP1));

        cerrar(c.dj().token(), c.idSesion(), idRonda)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52108"));
        votarDesempate(c.asistenteB().token(), c.idSesion(), idRonda, idP1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52108"));
    }

    @Test
    void sinEmpateNoAbreYRechazaCandidatasInvalidas() throws Exception {
        Contexto c = prepararSesion();
        configurarIntervalo(0);

        int idC1 = crearCancion(c.asistenteA().token(), "Sola " + sufijo(), "Artista Uno");
        int idC2 = crearCancion(c.asistenteA().token(), "Pendiente " + sufijo(), "Artista Dos");
        int idP1 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC1)
                .andExpect(status().isCreated()));
        int idP2 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC2)
                .andExpect(status().isCreated()));
        decidir(c.dj().token(), c.idSesion(), idP1, "APROBAR", null)
                .andExpect(status().isOk());
        votar(c.asistenteB().token(), c.idSesion(), idP1).andExpect(status().isNoContent());

        abrir(c.dj().token(), c.idSesion(), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52111"));

        abrir(c.dj().token(), c.idSesion(), List.of(idP1, idP2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52110"));

        abrir(c.dj().token(), 999999, null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("sql_52105"));
    }

    @Test
    void elCierreAutomaticoCierraLaRondaVencida() throws Exception {
        Contexto c = prepararSesion();
        configurarIntervalo(0);
        configurarDuracionDesempate(10);

        int idC1 = crearCancion(c.asistenteA().token(), "Primera " + sufijo(), "Artista Uno");
        int idC2 = crearCancion(c.asistenteB().token(), "Segunda " + sufijo(), "Artista Dos");
        int idP1 = idDe(proponer(c.asistenteA().token(), c.idSesion(), idC1)
                .andExpect(status().isCreated()));
        int idP2 = idDe(proponer(c.asistenteB().token(), c.idSesion(), idC2)
                .andExpect(status().isCreated()));
        decidir(c.dj().token(), c.idSesion(), idP1, "APROBAR", null)
                .andExpect(status().isOk());
        decidir(c.dj().token(), c.idSesion(), idP2, "APROBAR", null)
                .andExpect(status().isOk());
        votar(c.asistenteA().token(), c.idSesion(), idP1).andExpect(status().isNoContent());
        votar(c.asistenteB().token(), c.idSesion(), idP2).andExpect(status().isNoContent());

        MvcResult apertura = abrir(c.dj().token(), c.idSesion(), null)
                .andExpect(status().isOk())
                .andReturn();
        int idRonda = JsonPath.read(apertura.getResponse().getContentAsString(), "$.idRonda");

        consultar(c.dj().token(), c.idSesion())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ronda.estado").value("ABIERTA"))
                .andExpect(jsonPath("$.ronda.segundosRestantes").value(
                        org.hamcrest.Matchers.allOf(
                                org.hamcrest.Matchers.greaterThanOrEqualTo(1),
                                org.hamcrest.Matchers.lessThanOrEqualTo(10))));

        DesempateRonda ronda = rondas.findById(idRonda).orElseThrow();
        ronda.setFechaCierrePrevista(Instant.now().minusSeconds(2));
        rondas.saveAndFlush(ronda);

        assertEquals(1, desempates.cerrarVencidas());
        assertEquals(0, desempates.cerrarVencidas());

        MvcResult consulta = consultar(c.dj().token(), c.idSesion())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ronda.estado").value("CERRADA"))
                .andExpect(jsonPath("$.ronda.segundosRestantes").value(0))
                .andReturn();
        List<Map<String, Object>> candidatas = JsonPath.read(
                consulta.getResponse().getContentAsString(), "$.candidatas");
        Map<String, Object> ganadora = candidatas.stream()
                .filter(fila -> Boolean.TRUE.equals(fila.get("ganadora")))
                .findFirst()
                .orElseThrow();
        assertEquals(idP1, ((Number) ganadora.get("idPropuesta")).intValue());

        cerrar(c.dj().token(), c.idSesion(), idRonda)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("sql_52108"));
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

        Registro dj = registrar("DJ Desempate");
        asignarMiembro(tokenAdmin, discoteca.getIdDiscoteca(), dj.correo(), "DJ", List.of(idSala))
                .andExpect(status().isOk());
        String tokenDj = token(dj.correo(), CLAVE);

        MvcResult sesion = mockMvc.perform(post("/api/sesiones")
                        .header("Authorization", "Bearer " + tokenDj)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idSala":%d,"nombre":"Desempate %s"}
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

    private ResultActions abrir(String token, int idSesion, List<Integer> idPropuestas)
            throws Exception {

        if (idPropuestas == null) {
            return mockMvc.perform(post("/api/sesiones/{id}/desempate", idSesion)
                    .header("Authorization", "Bearer " + token));
        }
        String ids = idPropuestas.stream().map(String::valueOf)
                .reduce((a, b) -> a + "," + b).orElse("");
        return mockMvc.perform(post("/api/sesiones/{id}/desempate", idSesion)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"idPropuestas":[%s]}
                        """.formatted(ids)));
    }

    private ResultActions consultar(String token, int idSesion) throws Exception {
        return mockMvc.perform(get("/api/sesiones/{id}/desempate", idSesion)
                .header("Authorization", "Bearer " + token));
    }

    private ResultActions votarDesempate(String token, int idSesion, int idRonda,
            int idPropuesta) throws Exception {

        return mockMvc.perform(post("/api/sesiones/{id}/desempate/{r}/votos",
                idSesion, idRonda)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"idPropuesta":%d}
                        """.formatted(idPropuesta)));
    }

    private ResultActions cerrar(String token, int idSesion, int idRonda) throws Exception {
        return mockMvc.perform(post("/api/sesiones/{id}/desempate/{r}/cerrar",
                idSesion, idRonda)
                .header("Authorization", "Bearer " + token));
    }

    private void configurarIntervalo(int segundos) {
        ConfiguracionPropuesta fila = configuracion.findById((short) 1).orElseThrow();
        fila.setSegundosEntrePropuestas(segundos);
        configuracion.saveAndFlush(fila);
    }

    private void configurarDuracionDesempate(int segundos) {
        ConfiguracionPropuesta fila = configuracion.findById((short) 1).orElseThrow();
        fila.setDuracionDesempateSegundos(segundos);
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
        String correo = "desempate." + sufijo + "@clubbeat.local";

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
