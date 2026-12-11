package com.sandoval.clubbeat.controller;

import com.jayway.jsonpath.JsonPath;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.entity.DjSala;
import com.sandoval.clubbeat.entity.Membresia;
import com.sandoval.clubbeat.entity.Sala;
import com.sandoval.clubbeat.entity.SesionMusical;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.entity.enums.EstadoSesion;
import com.sandoval.clubbeat.entity.enums.RolMembresia;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
import com.sandoval.clubbeat.repository.DjSalaRepository;
import com.sandoval.clubbeat.repository.MembresiaRepository;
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
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
class CatalogoControllerTests {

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
    private MembresiaRepository membresias;

    @Autowired
    private DjSalaRepository djSalas;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private SesionMusicalRepository sesiones;

    @Test
    void elAdminCreaUnaSalaYApareceEnElCatalogo() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        String nombre = "Sala " + sufijo();
        String token = tokenDemo();

        MvcResult creada = mockMvc.perform(post("/api/discotecas/{id}/salas", idDiscoteca)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"  %s  ","descripcion":"  Pista nueva  "}
                                """.formatted(nombre)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location",
                        startsWith("/api/discotecas/" + idDiscoteca + "/salas/")))
                .andExpect(jsonPath("$.idSala").isNumber())
                .andExpect(jsonPath("$.idDiscoteca").value(idDiscoteca))
                .andExpect(jsonPath("$.nombre").value(nombre))
                .andExpect(jsonPath("$.descripcion").value("Pista nueva"))
                .andExpect(jsonPath("$.activa").value(true))
                .andExpect(jsonPath("$.sesionesEnCurso").value(0))
                .andReturn();

        int idSala = JsonPath.read(creada.getResponse().getContentAsString(), "$.idSala");

        mockMvc.perform(get("/api/discotecas/{id}/salas", idDiscoteca)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.idSala == %d)]".formatted(idSala)).isNotEmpty());
    }

    @Test
    void elAdminNoPuedeCrearDosSalasConElMismoNombre() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        String nombre = "Repetida " + sufijo();
        String token = tokenDemo();

        crearSala(token, idDiscoteca, nombre, null).andExpect(status().isCreated());

        mockMvc.perform(post("/api/discotecas/{id}/salas", idDiscoteca)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"%s"}
                                """.formatted(nombre.toUpperCase(Locale.ROOT))))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigo").value("sql_52033"));
    }

    @Test
    void laSalaRequiereNombreYRespetaLongitudes() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        String token = tokenDemo();

        mockMvc.perform(post("/api/discotecas/{id}/salas", idDiscoteca)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("datos_invalidos"));

        crearSala(token, idDiscoteca, "x".repeat(101), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52034"));

        crearSala(token, idDiscoteca, "Sala " + sufijo(), "y".repeat(501))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52034"));
    }

    @Test
    void unAsistenteNoPuedeAdministrarLaDiscoteca() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        Registro asistente = registrar();

        mockMvc.perform(post("/api/discotecas/{id}/salas", idDiscoteca)
                        .header("Authorization", "Bearer " + asistente.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Sala ajena %s"}
                                """.formatted(sufijo())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));

        mockMvc.perform(post("/api/discotecas/{id}/miembros", idDiscoteca)
                        .header("Authorization", "Bearer " + asistente.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s","rol":"DJ","idsSalas":[%d]}
                                """.formatted(asistente.correo(), idSalaPrincipal(idDiscoteca))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));
    }

    @Test
    void elAdminAsignaDjYSoloVeSusSalas() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        int salaUno = idSalaPrincipal(idDiscoteca);
        String token = tokenDemo();

        MvcResult segunda = crearSala(token, idDiscoteca, "Sala B " + sufijo(), null)
                .andExpect(status().isCreated())
                .andReturn();
        int salaDos = JsonPath.read(segunda.getResponse().getContentAsString(), "$.idSala");

        Registro djUno = registrar();
        Registro djDos = registrar();

        asignarMiembro(token, idDiscoteca, djUno.correo(), "DJ", List.of(salaUno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idMembresia").isNumber());
        asignarMiembro(token, idDiscoteca, djDos.correo(), "DJ", List.of(salaDos))
                .andExpect(status().isOk());

        MvcResult misSalas = mockMvc.perform(get("/api/dj/salas")
                        .header("Authorization", "Bearer " + djUno.token()))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> filasDj = JsonPath.read(
                misSalas.getResponse().getContentAsString(), "$");
        assertEquals(1, filasDj.size());
        assertEquals(salaUno, ((Number) filasDj.get(0).get("idSala")).intValue());

        MvcResult panel = mockMvc.perform(get("/api/discotecas/{id}/dj-salas", idDiscoteca)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        Map<String, Object> filaSalaUno = filaDjSala(panel, salaUno);
        assertEquals(djUno.correo(), filaSalaUno.get("correoDJ"));
        assertTrue(((Number) filaSalaUno.get("idMembresiaDJ")).intValue() > 0);
        assertTrue(((Number) filaSalaUno.get("idUsuarioDJ")).intValue() > 0);
        assertTrue(filaSalaUno.get("nombreDJ").toString().startsWith("DJ "));

        Map<String, Object> filaSalaDos = filaDjSala(panel, salaDos);
        assertEquals(djDos.correo(), filaSalaDos.get("correoDJ"));
    }

    @Test
    void elDjSinSalaEsRechazado() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        Registro dj = registrar();

        asignarMiembro(tokenDemo(), idDiscoteca, dj.correo(), "DJ", List.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52031"));
    }

    @Test
    void noSePuedeAsignarUnaSalaDeOtraDiscoteca() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        Discoteca otra = nuevaDiscoteca();
        Sala salaAjena = nuevaSala(otra, "Sala externa " + sufijo());
        Registro dj = registrar();
        String token = tokenDemo();

        asignarMiembro(token, idDiscoteca, dj.correo(), "DJ", List.of(salaAjena.getIdSala()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52032"));

        mockMvc.perform(post("/api/discotecas/{id}/salas/{sala}/dj", idDiscoteca,
                        salaAjena.getIdSala())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s"}
                                """.formatted(dj.correo())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52032"));
    }

    @Test
    void seAsignaYQuitaElDjDeUnaSala() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        int idSala = idSalaPrincipal(idDiscoteca);
        Registro dj = registrar();
        String token = tokenDemo();

        asignarMiembro(token, idDiscoteca, dj.correo(), "DJ", List.of(idSala))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/discotecas/{id}/salas/{sala}/dj", idDiscoteca, idSala)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":" %s "}
                                """.formatted(dj.correo())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSala").value(idSala))
                .andExpect(jsonPath("$.correo").value(dj.correo()));

        MvcResult panel = mockMvc.perform(get("/api/discotecas/{id}/dj-salas", idDiscoteca)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(dj.correo(), filaDjSala(panel, idSala).get("correoDJ"));

        mockMvc.perform(delete("/api/discotecas/{id}/salas/{sala}/dj", idDiscoteca, idSala)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idSala").value(idSala));

        MvcResult panelSinDj = mockMvc.perform(get("/api/discotecas/{id}/dj-salas", idDiscoteca)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertNull(filaDjSala(panelSinDj, idSala).get("idMembresiaDJ"));
        assertTrue(djSalas.findBySala_IdSalaAndActivaTrue(idSala).isEmpty());

        mockMvc.perform(get("/api/dj/salas")
                        .header("Authorization", "Bearer " + dj.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void elListadoDeDiscotecasPriorizaElRolDeMayorPrivilegio() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        Usuario demo = usuarios.findByCorreo(CORREO_DEMO).orElseThrow();

        Membresia comoDj = new Membresia();
        comoDj.setUsuario(demo);
        comoDj.setDiscoteca(discotecas.findById(idDiscoteca).orElseThrow());
        comoDj.setRol(RolMembresia.DJ);
        comoDj.setActiva(true);
        comoDj.setFechaAsignacion(Instant.now());
        membresias.saveAndFlush(comoDj);

        MvcResult catalogo = mockMvc.perform(get("/api/discotecas")
                        .header("Authorization", "Bearer " + tokenDemo()))
                .andExpect(status().isOk())
                .andReturn();
        List<String> roles = JsonPath.read(catalogo.getResponse().getContentAsString(),
                "$[?(@.idDiscoteca == " + idDiscoteca + ")].miRol");
        assertEquals(List.of("ADMIN_DISCOTECA"), roles);

        Registro asistente = registrar();
        mockMvc.perform(get("/api/discotecas")
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void elListadoDeSesionesExigeAccesoALaDiscoteca() throws Exception {
        int idDiscoteca = idDiscotecaDemo();
        int idSala = idSalaPrincipal(idDiscoteca);
        Usuario demo = usuarios.findByCorreo(CORREO_DEMO).orElseThrow();
        int idMembresiaAdmin = membresias
                .findByUsuario_IdUsuarioAndDiscoteca_IdDiscotecaAndRol(
                        demo.getIdUsuario(), idDiscoteca, RolMembresia.ADMIN_DISCOTECA)
                .orElseThrow()
                .getIdMembresia();

        SesionMusical sesion = new SesionMusical();
        sesion.setIdDiscoteca(idDiscoteca);
        sesion.setIdSala(idSala);
        sesion.setIdMembresiaDj(idMembresiaAdmin);
        sesion.setNombre("Sesión " + sufijo());
        sesion.setEstado(EstadoSesion.PROGRAMADA);
        sesion.setInicioProgramado(Instant.now().plusSeconds(3600));
        sesiones.saveAndFlush(sesion);

        MvcResult listado = mockMvc.perform(get("/api/discotecas/{id}/sesiones", idDiscoteca)
                        .header("Authorization", "Bearer " + tokenDemo()))
                .andExpect(status().isOk())
                .andReturn();

        List<Map<String, Object>> filas = JsonPath.read(
                listado.getResponse().getContentAsString(),
                "$[?(@.idSesion == " + sesion.getIdSesion() + ")]");
        assertEquals(1, filas.size());
        assertEquals("PROGRAMADA", filas.get(0).get("estado"));
        assertEquals(idSala, ((Number) filas.get(0).get("idSala")).intValue());
        assertEquals("Sala Principal", filas.get(0).get("sala"));
        assertEquals(false, filas.get(0).get("codigoVigente"));

        Registro asistente = registrar();
        mockMvc.perform(get("/api/discotecas/{id}/sesiones", idDiscoteca)
                        .header("Authorization", "Bearer " + asistente.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("sql_52021"));
    }

    private org.springframework.test.web.servlet.ResultActions crearSala(
            String token, int idDiscoteca, String nombre, String descripcion) throws Exception {
        String cuerpo = descripcion == null
                ? """
                {"nombre":"%s"}
                """.formatted(nombre)
                : """
                {"nombre":"%s","descripcion":"%s"}
                """.formatted(nombre, descripcion);

        return mockMvc.perform(post("/api/discotecas/{id}/salas", idDiscoteca)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo));
    }

    private org.springframework.test.web.servlet.ResultActions asignarMiembro(
            String token, int idDiscoteca, String correo, String rol, List<Integer> idsSalas)
            throws Exception {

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

    private static Map<String, Object> filaDjSala(MvcResult resultado, int idSala)
            throws Exception {
        List<Map<String, Object>> filas = JsonPath.read(
                resultado.getResponse().getContentAsString(),
                "$[?(@.idSala == " + idSala + ")]");
        assertFalse(filas.isEmpty(), "No se encontró la sala " + idSala);
        return filas.get(0);
    }

    private int idDiscotecaDemo() {
        return discotecas.findByActivaTrueOrderByNombreAsc().stream()
                .filter(discoteca -> "ClubBeat Demo".equals(discoteca.getNombre()))
                .findFirst()
                .orElseThrow()
                .getIdDiscoteca();
    }

    private int idSalaPrincipal(int idDiscoteca) {
        return salas.findByDiscoteca_IdDiscotecaOrderByNombreAsc(idDiscoteca).stream()
                .filter(sala -> "Sala Principal".equals(sala.getNombre()))
                .findFirst()
                .orElseThrow()
                .getIdSala();
    }

    private Discoteca nuevaDiscoteca() {
        Discoteca discoteca = new Discoteca();
        discoteca.setNombre("Otra " + sufijo());
        discoteca.setDireccion("Calle " + sufijo());
        discoteca.setActiva(true);
        discoteca.setFechaRegistro(Instant.now());
        return discotecas.saveAndFlush(discoteca);
    }

    private Sala nuevaSala(Discoteca discoteca, String nombre) {
        Sala sala = new Sala();
        sala.setDiscoteca(discoteca);
        sala.setNombre(nombre);
        sala.setActiva(true);
        return salas.saveAndFlush(sala);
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
        String correo = "dj." + sufijo() + "@clubbeat.local";

        MvcResult resultado = mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"DJ %s","correo":"%s","contrasena":"%s"}
                                """.formatted(sufijo(), correo, CLAVE)))
                .andExpect(status().isCreated())
                .andReturn();

        String cuerpo = resultado.getResponse().getContentAsString();
        int idUsuario = JsonPath.read(cuerpo, "$.usuario.idUsuario");
        String token = JsonPath.read(cuerpo, "$.token");
        return new Registro(idUsuario, correo, token);
    }

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    private record Registro(int idUsuario, String correo, String token) {
    }
}
