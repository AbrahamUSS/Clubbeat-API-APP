package com.sandoval.clubbeat.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SaludControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void saludRespondeSinAutenticacion() throws Exception {
		mockMvc.perform(get("/api/salud"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("ok"))
				.andExpect(jsonPath("$.aplicacion").value("clubbeat-api"))
				.andExpect(jsonPath("$.baseDeDatos").value("ok"));
	}
}
