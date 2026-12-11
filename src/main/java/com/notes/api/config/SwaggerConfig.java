package com.notes.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI notesOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Notes Taking API (JWT + Google OAuth2)")
                        .version("1.0.0")
                        .description("""
                                Backend-only Java 21 / Spring Boot REST API for managing personal notes.
                                
                                Supports:
                                - Local registration & login (`POST /auth/register`, `POST /auth/login`)
                                - Google (Gmail) OAuth2 login (`GET /oauth2/authorization/google` and `POST /auth/oauth2/google/token`)
                                - Setting custom username & password for Google or local accounts (`PUT /profile/credentials`)
                                - Full Note CRUD, search, exact match, pagination, sorting, and AI summarization
                                """))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .name("bearerAuth")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
