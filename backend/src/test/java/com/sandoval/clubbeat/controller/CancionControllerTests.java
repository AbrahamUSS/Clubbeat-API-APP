package com.sandoval.clubbeat.controller;

import com.jayway.jsonpath.JsonPath;
import com.sandoval.clubbeat.entity.Discoteca;
import com.sandoval.clubbeat.repository.DiscotecaRepository;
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
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CancionControllerTests {

    private static final String CORREO_DEMO = "demo@clubbeat.local";
    private static final String CLAVE_DEMO = "ClubBeat2026";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DiscotecaRepository discotecas;

    @Autowired
    private SalaRepository salas;

    @Test
    void creaCancionYDevuelveLaExistenteSinDistinguirMayusculas() throws Exception {
        String token = tokenDemo();
        String marca = sufijo();

        MvcResult nueva = mockMvc.perform(post("/api/canciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"  La Tortura %s ","artista":"Shakira",
                                 "version":"Original","genero":"Pop","duracionSegundos":210}
                                """.formatted(marca)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/canciones/")))
                .andExpect(jsonPath("$.idCancion").isNumber())
                .andExpect(jsonPath("$.esNueva").value(true))
                .andReturn();

        int idCancion = JsonPath.read(nueva.getResponse().getContentAsString(), "$.idCancion");

        mockMvc.perform(post("/api/canciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"la tortura %s","artista":"SHAKIRA"}
                                """.formatted(marca)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idCancion").value(idCancion))
                .andExpect(jsonPath("$.esNueva").value(false));

        MvcResult busqueda = mockMvc.perform(get("/api/canciones")
                        .param("texto", "LA TORTURA " + marca)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andReturn();

        org.junit.jupiter.api.Assertions.assertEquals(
                "La Tortura " + marca,
                JsonPath.read(busqueda.getResponse().getContentAsString(), "$[0].titulo"));
    }

    @Test
    void rechazaCancionesInvalidasYRespetaElLimiteDeResultados() throws Exception {
        String token = tokenDemo();

        mockMvc.perform(post("/api/canciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"   ","artista":"Artista"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("cancion_requerida"));

        mockMvc.perform(post("/api/canciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Duracion %s","artista":"Artista","duracionSegundos":0}
                                """.formatted(sufijo())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("sql_52120"));

        mockMvc.perform(get("/api/canciones")
                        .param("limite", "500")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(org.hamcrest.Matchers.lessThanOrEqualTo(100)));
    }

    private String tokenDemo() throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s","contrasena":"%s"}
                                """.formatted(CORREO_DEMO, CLAVE_DEMO)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.token");
    }

    private Discoteca discotecaDemo() {
        return discotecas.findByActivaTrueOrderByNombreAsc().stream()
                .filter(discoteca -> "ClubBeat Demo".equals(discoteca.getNombre()))
                .findFirst()
                .orElseThrow();
    }

    private static String sufijo() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}
