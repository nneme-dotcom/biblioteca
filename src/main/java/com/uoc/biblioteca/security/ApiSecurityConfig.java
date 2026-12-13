package com.uoc.biblioteca.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

// Producto 4: reglas de seguridad solo para la API (/api/**).
// Va antes (@Order(1)) que la cadena de la web (SecurityConfig), que sigue con su login por sesión.
// La API no guarda sesión ni usa CSRF: cada petición se valida sola.
@Configuration
public class ApiSecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .authorizeHttpRequests(auth -> auth
                // Catálogo público: se puede consultar sin identificarse.
                .requestMatchers(HttpMethod.GET, "/api/libros", "/api/libros/*", "/api/autores").permitAll()
                // Todo lo demás de la API queda cerrado.
                .anyRequest().denyAll())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.disable());
        return http.build();
    }
}
