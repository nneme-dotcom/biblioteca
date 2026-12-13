package com.uoc.biblioteca.api.dto;

// Lo que se manda a POST /api/auth/login: las mismas credenciales que en el formulario web.
public record LoginRequest(String email, String password) {
}
