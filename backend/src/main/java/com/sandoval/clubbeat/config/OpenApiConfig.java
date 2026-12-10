package com.sandoval.clubbeat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI clubbeatOpenApi() {
        return new OpenAPI().info(new Info()
                .title("ClubBeat API")
                .version("0.1.0")
                .description("API de la migración ClubBeat a Spring Boot: discotecas, salas, sesiones, propuestas y votos.")
                .contact(new Contact().name("ClubBeat"))
                .license(new License().name("Uso privado")));
    }
}
