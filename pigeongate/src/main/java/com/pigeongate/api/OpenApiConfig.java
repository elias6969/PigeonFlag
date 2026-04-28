package com.pigeongate.api;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI pigeonFlagOpenApi() {
        SecurityScheme bearer = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("Admin JWT obtained from POST /api/v1/auth/login");

        SecurityScheme apiKey = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY)
                .in(SecurityScheme.In.HEADER)
                .name("X-API-Key")
                .description("Per-environment API key created in the dashboard");

        return new OpenAPI()
                .info(new Info()
                        .title("PigeonFlag API")
                        .version("v1")
                        .description("Self-hosted feature flag service: projects, environments, " +
                                "API keys, flags, and a public evaluation endpoint.")
                        .license(new License().name("MIT")))
                .components(new Components()
                        .addSecuritySchemes("BearerAuth", bearer)
                        .addSecuritySchemes("ApiKeyAuth", apiKey));
    }
}
