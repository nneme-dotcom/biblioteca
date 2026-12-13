package com.uoc.biblioteca;

import com.uoc.biblioteca.controller.VistaLibros;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Pruebas de las rutas JSON que usan las vistas 3D (estantería del socio y escritorio del admin).
// Lo más importante: el socio NUNCA recibe el email ni el teléfono de otros socios.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VistasTests {

    private static final String SOCIO = "lucia.fernandez@example.com";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private VistaLibros vistaLibros;

    @Autowired
    private EntityManagerFactory emf;

    @Test
    void laEstanteriaDelSocioNoTraeDatosPersonalesDeOtros() throws Exception {
        var quien = user(SOCIO).roles("USER");
        mvc.perform(get("/libros/datos").with(quien))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(55)))
                // Ni email ni teléfono en ningún préstamo.
                .andExpect(jsonPath("$[*].prestamo.email", everyItem(nullValue())))
                .andExpect(jsonPath("$[*].prestamo.telefono", everyItem(nullValue())))
                // En la ficha, del socio solo va la inicial y el apellido.
                .andExpect(jsonPath("$[*].historial[*].socio", everyItem(matchesPattern("^\\p{Lu}\\. .+|—$"))))
                // Cada libro de ejemplo trae su portada.
                .andExpect(jsonPath("$[*].portadaId", everyItem(notNullValue())));
    }

    @Test
    void lasFichasTraenElHistorialDePrestamos() throws Exception {
        var quien = user(SOCIO).roles("USER");
        // Libro 2 (El Aleph) lo tiene Lucía desde el 20-oct: es suyo y sale en su ficha.
        mvc.perform(get("/libros/datos").with(quien))
                .andExpect(jsonPath("$[?(@.id == 2)].historial[*].socio", hasItem("L. Fernández")))
                .andExpect(jsonPath("$[?(@.id == 2)].prestamo.propio", hasItem(true)));
    }

    @Test
    void elEscritorioDelAdminSiTraeQuienTieneCadaLibro() throws Exception {
        var quien = user("admin@biblioteca.com").roles("ADMIN");
        mvc.perform(get("/admin/panel/datos").with(quien))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 2)].prestamo.email", hasItem(SOCIO)));
    }

    @Test
    void unSocioNoEntraAlEscritorioDelAdmin() throws Exception {
        var quien = user(SOCIO).roles("USER");
        mvc.perform(get("/admin/panel/datos").with(quien)).andExpect(status().isForbidden());
    }

    @Test
    void sellarUnPrestamoDesdeLaEstanteria() throws Exception {
        var quien = user("martin.gomez@example.com").roles("USER");
        // Libro 4 (Bestiario) está disponible: 200 y el renglón nuevo con "M. Gómez".
        mvc.perform(post("/user/api/prestamos/4").with(quien).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true))
                .andExpect(jsonPath("$.socio").value("M. Gómez"));
        // Otra vez el mismo libro: 409 con el motivo.
        mvc.perform(post("/user/api/prestamos/4").with(quien).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.ok").value(false));
        // Un libro que no existe: 404.
        mvc.perform(post("/user/api/prestamos/9999").with(quien).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void laVista3DSeArmaConPocasConsultas() {
        // Antes había una consulta por cada libro para traer sus autores (55 libros → más de 55).
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        vistaLibros.armar(Set.of(), true, null);
        assertThat(stats.getPrepareStatementCount()).isLessThanOrEqualTo(3);
    }
}
