package com.uoc.biblioteca.api;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Producto 4: pruebas automáticas de la API. Son las mismas comprobaciones que la colección
// de Postman, pero se ejecutan solas con .\mvnw test (base H2 en memoria, perfil "test").
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiRestTests {

    private static final String ADMIN = "admin@biblioteca.com";
    private static final String SOCIO = "lucia.fernandez@example.com";

    @Autowired
    private MockMvc mvc;

    // Hace login por la API y devuelve el token.
    private String token(String email, String password) throws Exception {
        String json = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    // --- Catálogo público (sin token) ---

    @Test
    void catalogoPublicoSinToken() throws Exception {
        mvc.perform(get("/api/libros"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(15)))
                .andExpect(jsonPath("$[0].autores").isArray());
    }

    @Test
    void filtroDeDisponibles() throws Exception {
        mvc.perform(get("/api/libros").param("disponible", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].disponible", everyItem(org.hamcrest.Matchers.is(true))));
    }

    @Test
    void libroPorIdYNoEncontrado() throws Exception {
        mvc.perform(get("/api/libros/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Ficciones"));
        mvc.perform(get("/api/libros/9999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void autoresConSusLibros() throws Exception {
        mvc.perform(get("/api/autores"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombre", hasItem("Jorge Luis Borges")));
    }

    // --- Login y token ---

    @Test
    void loginIncorrectoDa401() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + ADMIN + "\",\"password\":\"mala\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenAlteradoDa401() throws Exception {
        String token = token(ADMIN, "admin123");
        mvc.perform(get("/api/auth/yo").header(HttpHeaders.AUTHORIZATION, bearer(token + "x")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void yoDevuelveAlDuenoDelToken() throws Exception {
        mvc.perform(get("/api/auth/yo").header(HttpHeaders.AUTHORIZATION, bearer(token(SOCIO, "usuario123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(SOCIO))
                .andExpect(jsonPath("$", not(hasKey("password"))));
    }

    // --- Rutas con token y roles ---

    @Test
    void usuariosSoloConTokenDeAdmin() throws Exception {
        mvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, bearer(token(SOCIO, "usuario123"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, bearer(token(ADMIN, "admin123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].email", hasItem(ADMIN)))
                .andExpect(jsonPath("$[0]", not(hasKey("password"))));
    }

    @Test
    void prestamosSoloConTokenDeSocio() throws Exception {
        mvc.perform(get("/api/prestamos/mis").header(HttpHeaders.AUTHORIZATION, bearer(token(ADMIN, "admin123"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/prestamos/mis").header(HttpHeaders.AUTHORIZATION, bearer(token(SOCIO, "usuario123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void socioPideUnLibroYNoPuedePedirloDosVeces() throws Exception {
        String socio = bearer(token(SOCIO, "usuario123"));
        // Libro 4 (Bestiario) está disponible en los datos de ejemplo.
        mvc.perform(post("/api/prestamos").header(HttpHeaders.AUTHORIZATION, socio)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"libroId\":4}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.libroId").value(4))
                .andExpect(jsonPath("$.devuelto").value(false));
        mvc.perform(post("/api/prestamos").header(HttpHeaders.AUTHORIZATION, socio)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"libroId\":4}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/prestamos").header(HttpHeaders.AUTHORIZATION, socio)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"libroId\":9999}"))
                .andExpect(status().isNotFound());
    }

    // --- Documentación ---

    @Test
    void swaggerDocumentaAlMenosCincoEndpoints() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths.length()", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }
}
