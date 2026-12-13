package com.uoc.biblioteca.api.dto;

import com.uoc.biblioteca.model.Autor;
import com.uoc.biblioteca.model.Libro;

import java.util.List;

// Un autor y los títulos que escribió.
public record AutorDto(Long id, String nombre, String nacionalidad, List<String> libros) {

    public static AutorDto de(Autor autor) {
        List<String> libros = autor.getLibros().stream()
                .map(Libro::getTitulo)
                .sorted()
                .toList();
        return new AutorDto(autor.getId(), autor.getNombre(), autor.getNacionalidad(), libros);
    }
}
