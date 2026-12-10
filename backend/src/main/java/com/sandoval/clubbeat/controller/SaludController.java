package com.sandoval.clubbeat.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salud")
public class SaludController {

    private final JdbcTemplate jdbcTemplate;
    private final String version;

    public SaludController(JdbcTemplate jdbcTemplate, @Value("${clubbeat.version:desconocida}") String version) {
        this.jdbcTemplate = jdbcTemplate;
        this.version = version;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> salud() {
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("estado", "ok");
        respuesta.put("aplicacion", "clubbeat-api");
        respuesta.put("version", version);
        respuesta.put("marco", "Spring Boot");
        respuesta.put("fecha", Instant.now().toString());
        respuesta.put("baseDeDatos", estadoBaseDeDatos());
        return ResponseEntity.ok(respuesta);
    }

    private String estadoBaseDeDatos() {
        try {
            Integer uno = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return Integer.valueOf(1).equals(uno) ? "ok" : "desconocido";
        } catch (RuntimeException ex) {
            return "error";
        }
    }
}
