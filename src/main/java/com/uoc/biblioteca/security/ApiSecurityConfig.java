package com.uoc.biblioteca.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

// Producto 4: reglas de seguridad solo para la API (/api/**).
// Va antes (@Order(1)) que la cadena de la web (SecurityConfig), que sigue con su login por sesión.
// La API no guarda sesión ni usa CSRF: cada petición trae su token en la cabecera
// "Authorization: Bearer <token>" y se valida sola.
@Configuration
public class ApiSecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        http
            .securityMatcher("/api/**")
            .authorizeHttpRequests(auth -> auth
                // Catálogo público y login: se usan sin token.
                .requestMatchers(HttpMethod.GET, "/api/libros", "/api/libros/*", "/api/autores").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                // Con token de administración: el listado de usuarios.
                .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                // Con token de socio: sus préstamos y pedir uno nuevo.
                .requestMatchers("/api/prestamos/**").hasRole("USER")
                // Lo demás de la API (por ejemplo /api/auth/yo) pide un token válido de cualquier rol.
                .anyRequest().authenticated())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(csrf -> csrf.disable())
            // "Resource server": Spring lee el token Bearer, comprueba firma y caducidad,
            // y si está bien deja pasar la petición con el usuario y sus roles.
            // Sin token o con uno malo responde 401; con un rol que no toca, 403.
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(rolesDelToken())));
        return http.build();
    }

    // La clave secreta con la que firmamos y comprobamos los tokens (HS256 pide 32 bytes o más).
    @Bean
    public SecretKey claveJwt(@Value("${app.jwt.secret}") String secreto) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret tiene que tener al menos 32 caracteres");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    // Firma los tokens nuevos (lo usa TokenService).
    @Bean
    public JwtEncoder jwtEncoder(SecretKey claveJwt) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt));
    }

    // Comprueba los tokens que llegan: firma, fecha de caducidad y que el emisor seamos nosotros.
    @Bean
    public JwtDecoder jwtDecoder(SecretKey claveJwt) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(claveJwt).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(TokenService.EMISOR));
        return decoder;
    }

    // Por defecto Spring busca los permisos en el claim "scope". Los nuestros van en "roles"
    // y ya traen el prefijo ROLE_ (ROLE_ADMIN, ROLE_USER), así que no le agregamos nada.
    private JwtAuthenticationConverter rolesDelToken() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
