package com.uoc.biblioteca.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Producto 4: los datos de portada de la documentación que se ve en Swagger UI.
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bibliotecaOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Biblioteca · FP065")
                        .version("1.0")
                        .description("API REST de la biblioteca: catálogo público y préstamos. "
                                + "Para las rutas con candado: pedí un token en POST /api/auth/login "
                                + "y pegalo en el botón Authorize.")
                        .contact(new Contact().name("Nadir Neme Rodriguez").email("nneme@uoc.edu")))
                // El esquema "bearerAuth" es el que hace aparecer el botón Authorize y los candados.
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
