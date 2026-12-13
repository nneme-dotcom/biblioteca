package com.uoc.biblioteca.repository;

import com.uoc.biblioteca.model.Prestamo;
import com.uoc.biblioteca.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// El archivero de los préstamos: guardar, buscar y borrar viene de regalo con Spring.
public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {

    // "Mis préstamos": los de un usuario, del más nuevo al más viejo.
    List<Prestamo> findByUsuarioOrderByFechaPrestamoDesc(Usuario usuario);

    // Todos los préstamos, del más viejo al más nuevo, con su libro y su socio en la MISMA consulta
    // (sin @EntityGraph serían una consulta más por cada préstamo). Lo usan las vistas 3D.
    @EntityGraph(attributePaths = {"libro", "usuario"})
    List<Prestamo> findAllByOrderByFechaPrestamoAsc();
}
