package com.sandoval.clubbeat.controller;

import com.jayway.jsonpath.JsonPath;
import com.sandoval.clubbeat.entity.Usuario;
import com.sandoval.clubbeat.repository.UsuarioRepository;
import com.sandoval.clubbeat.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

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
class AuthControllerTests {

    private static final String CLAVE = "ClaveSegura2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder hasher;

    @Autowired
    private JwtService jwtService;

    @Test
    void registroCreaCuentaDevuelveSesionYNormalizaCorreo() throws Exception {
        String correo = "  Nuevo." + sufijo() + "@ClubBeat.Local  ";
        String correoLimpio = correo.trim().toLowerCase(Locale.ROOT);

        MvcResult resultado = mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"  Ana Pérez  ","correo":"%s","contrasena":"%s"}
                                """.formatted(correo, CLAVE)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/auth/yo"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expira").isNotEmpty())
                .andExpect(jsonPath("$.usuario.nombre").value("Ana Pérez"))
                .andExpect(jsonPath("$.usuario.correo").value(correoLimpio))
                .andExpect(jsonPath("$.usuario.esAdministradorGeneral").value(false))
                .andExpect(jsonPath("$.usuario.membresias").isEmpty())
                .andReturn();

        String token = JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");

        mockMvc.perform(get("/api/auth/yo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.correo").value(correoLimpio))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.fechaRegistro").isNotEmpty());
    }

    @Test
    void loginDelAdministradorDemoIncluyeSuMembresia() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"  DEMO@CLUBBEAT.LOCAL ","contrasena":"ClubBeat2026"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.correo").value("demo@clubbeat.local"))
                .andExpect(jsonPath("$.usuario.esAdministradorGeneral").value(true))
                .andExpect(jsonPath("$.usuario.membresias[0].discoteca").value("ClubBeat Demo"))
                .andExpect(jsonPath("$.usuario.membresias[0].rol").value("ADMIN_DISCOTECA"));
    }

    @Test
    void registroRechazaCorreoDuplicado() throws Exception {
        String cuerpo = """
                {"nombre":"Duplicado","correo":"duplicado.%s@clubbeat.local","contrasena":"%s"}
                """.formatted(sufijo(), CLAVE);

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.codigo").value("correo_duplicado"))
                .andExpect(jsonPath("$.title").value("Conflicto"));
    }

    @Test
    void registroRechazaContrasenaDebil() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Débil","correo":"debil.%s@clubbeat.local","contrasena":"sololetras"}
                                """.formatted(sufijo())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("contrasena_debil"));
    }

    @Test
    void registroRechazaContrasenaCorta() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Corta","correo":"corta.%s@clubbeat.local","contrasena":"a1"}
                                """.formatted(sufijo())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("contrasena_corta"));
    }

    @Test
    void registroRechazaCorreoInvalido() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Correo","correo":"sin-arroba","contrasena":"%s"}
                                """.formatted(CLAVE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("correo_invalido"));
    }

    @Test
    void registroRechazaNombreVacio() throws Exception {
        mockMvc.perform(post("/api/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"   ","correo":"vacio.%s@clubbeat.local","contrasena":"%s"}
                                """.formatted(sufijo(), CLAVE)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("nombre_invalido"));
    }

    @Test
    void loginRechazaCredencialesIncorrectas() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"demo@clubbeat.local","contrasena":"Incorrecta2026"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("no_autorizado"));
    }

    @Test
    void loginRechazaCuentaDesactivada() throws Exception {
        String correo = "inactivo." + sufijo() + "@clubbeat.local";
        Usuario usuario = new Usuario();
        usuario.setNombre("Inactivo");
        usuario.setCorreo(correo);
        usuario.setHashContrasena(hasher.encode(CLAVE));
        usuario.setEsAdministradorGeneral(false);
        usuario.setActivo(false);
        usuario.setFechaRegistro(Instant.now());
        usuarios.saveAndFlush(usuario);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s","contrasena":"%s"}
                                """.formatted(correo, CLAVE)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("prohibido"));
    }

    @Test
    void perfilSinTokenDevuelveProblemDetails401() throws Exception {
        mockMvc.perform(get("/api/auth/yo"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.codigo").value("no_autorizado"))
                .andExpect(jsonPath("$.title").value("No autorizado"))
                .andExpect(jsonPath("$.instance").value("/api/auth/yo"));
    }

    @Test
    void perfilRechazaTokenAlterado() throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"demo@clubbeat.local","contrasena":"ClubBeat2026"}
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String token = JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");

        mockMvc.perform(get("/api/auth/yo")
                        .header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.codigo").value("no_autorizado"))
                .andExpect(jsonPath("$.detail").value("El token es inválido o ha expirado."));
    }

    @Test
    void perfilRechazaTokenVencido() throws Exception {
        Usuario demo = usuarios.findByCorreo("demo@clubbeat.local").orElseThrow();
        JwtService.TokenJwt vencido = jwtService.crearConExpiracion(
                demo, List.of(), Instant.now().minusSeconds(60));

        mockMvc.perform(get("/api/auth/yo")
                        .header("Authorization", "Bearer " + vencido.token()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.codigo").value("no_autorizado"));
    }

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
