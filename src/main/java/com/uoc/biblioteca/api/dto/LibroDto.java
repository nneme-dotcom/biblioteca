package com.uoc.biblioteca.api.dto;

import com.uoc.biblioteca.model.Autor;
import com.uoc.biblioteca.model.Libro;

import java.util.Comparator;
import java.util.List;

// Lo que la API cuenta de un libro. No devolvemos la entidad tal cual porque
// arrastraría préstamos y seguidores (y con ellos datos de los socios).
public record LibroDto(Long id, String titulo, String isbn, Integer anio, boolean disponible, List<String> autores) {

    public static LibroDto de(Libro libro) {
        List<String> autores = libro.getAutores().stream()
                .sorted(Comparator.comparing(Autor::getNombre))
                .map(Autor::getNombre)
                .toList();
        return new LibroDto(libro.getId(), libro.getTitulo(), libro.getIsbn(), libro.getAnio(),
                libro.isDisponible(), autores);
    }
}
