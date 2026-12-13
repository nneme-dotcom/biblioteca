package com.uoc.biblioteca;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// Comprueba que la app arranca entera (con la base H2 del perfil "test").
@SpringBootTest
@ActiveProfiles("test")
class BibliotecaApplicationTests {

	@Test
	void contextLoads() {
	}

}
