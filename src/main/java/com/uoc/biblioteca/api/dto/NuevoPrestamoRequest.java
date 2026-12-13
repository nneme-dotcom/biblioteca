package com.uoc.biblioteca.api.dto;

// Lo que se manda a POST /api/prestamos: solo el libro. El socio sale del token.
public record NuevoPrestamoRequest(Long libroId) {
}
