package com.uoc.biblioteca.api.dto;

import com.uoc.biblioteca.model.Prestamo;

import java.time.LocalDate;

// Un préstamo visto desde la API: qué libro, cuándo y si ya volvió.
public record PrestamoDto(Long id, Long libroId, String titulo, LocalDate fechaPrestamo,
                          LocalDate fechaDevolucionPrevista, boolean devuelto) {

    public static PrestamoDto de(Prestamo p) {
        return new PrestamoDto(p.getId(), p.getLibro().getId(), p.getLibro().getTitulo(),
                p.getFechaPrestamo(), p.getFechaDevolucionPrevista(), p.isDevuelto());
    }
}
