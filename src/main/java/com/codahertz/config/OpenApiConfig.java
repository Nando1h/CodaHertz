package com.codahertz.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI codaHertzOpenAPI() {
        final String esquema = "BearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("CodaHertz API")
                        .version("1.0.0")
                        .description("API REST de CodaHertz: artistas, géneros, canciones, usuarios y playlists.")
                        .contact(new Contact().name("Equipo CodaHertz")))
                .addSecurityItem(new SecurityRequirement().addList(esquema))
                .components(new Components().addSecuritySchemes(esquema, new SecurityScheme()
                        .name(esquema)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Pega el token que devuelve /api/auth/login o /api/auth/register (sin escribir 'Bearer ').")));
    }
}
