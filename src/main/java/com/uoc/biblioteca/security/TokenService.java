package com.uoc.biblioteca.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

// Producto 4: fabrica los tokens JWT que devuelve POST /api/auth/login.
// Un JWT son tres partes separadas por puntos: cabecera, datos (claims) y firma.
// La firma (HS256 con nuestra clave) hace que nadie pueda cambiar los datos sin que se note.
@Service
public class TokenService {

    // Quién firma el token. Al validarlo, Spring comprueba que lo firmamos nosotros.
    static final String EMISOR = "biblioteca-fp065";

    private final JwtEncoder jwtEncoder;
    private final long minutos;

    public TokenService(JwtEncoder jwtEncoder, @Value("${app.jwt.minutos:60}") long minutos) {
        this.jwtEncoder = jwtEncoder;
        this.minutos = minutos;
    }

    public String generar(UserDetails usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .issuedAt(ahora)
                .expiresAt(ahora.plus(minutos, ChronoUnit.MINUTES))
                // "sub" (subject): a quién pertenece el token. Usamos el email, como en el login web.
                .subject(usuario.getUsername())
                // Los roles viajan dentro del token, así no hay que ir a la BD en cada petición.
                .claim("roles", roles(usuario))
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
    }

    public List<String> roles(UserDetails usuario) {
        return usuario.getAuthorities().stream().map(GrantedAuthority::getAuthority).sorted().toList();
    }

    public long segundosDeVida() {
        return minutos * 60;
    }
}
