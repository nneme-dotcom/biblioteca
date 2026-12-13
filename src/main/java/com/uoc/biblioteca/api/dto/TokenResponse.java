package com.uoc.biblioteca.api.dto;

import java.util.List;

// La respuesta del login: el token y para cuánto tiempo sirve.
// Se usa en la cabecera Authorization: Bearer <token>.
public record TokenResponse(String token, String tipo, long expiraEnSegundos, String email, List<String> roles) {
}
