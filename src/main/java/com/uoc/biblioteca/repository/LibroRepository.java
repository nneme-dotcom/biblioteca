package com.uoc.biblioteca.repository;

import com.uoc.biblioteca.model.Libro;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// El archivero de los libros: guardar, buscar y borrar viene de regalo con Spring.
public interface LibroRepository extends JpaRepository<Libro, Long> {

    // Todos los libros con sus autores en una sola consulta (para las vistas 3D).
    // Sin @EntityGraph, Hibernate haría una consulta más por cada libro para traer sus autores.
    @EntityGraph(attributePaths = "autores")
    List<Libro> findAllByOrderByIdAsc();
}
