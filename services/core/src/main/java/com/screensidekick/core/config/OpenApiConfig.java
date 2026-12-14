package com.screensidekick.core.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI screenSidekickOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("ScreenSidekick Core API")
                        .version("0.1.0")
                        .description("Core microservice for Auth, Catalogue, Watchlist & Progress, and AI Chat BFF"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
