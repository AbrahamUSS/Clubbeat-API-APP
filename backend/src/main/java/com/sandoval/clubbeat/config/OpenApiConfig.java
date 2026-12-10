package com.sandoval.clubbeat.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI clubbeatOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ClubBeat API")
                        .version("0.3.0")
                        .description("API de la migración ClubBeat a Spring Boot: discotecas, salas, "
                                + "sesiones, propuestas y votos.")
                        .contact(new Contact().name("ClubBeat"))
                        .license(new License().name("Uso privado")))
                .components(new Components().addSecuritySchemes("bearer",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearer"));
    }
}
