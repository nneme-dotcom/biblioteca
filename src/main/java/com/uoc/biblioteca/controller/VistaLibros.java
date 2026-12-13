package com.uoc.biblioteca.controller;

import com.uoc.biblioteca.dto.LibroVista;
import com.uoc.biblioteca.dto.PrestamoVista;
import com.uoc.biblioteca.dto.RenglonFicha;
import com.uoc.biblioteca.model.Autor;
import com.uoc.biblioteca.model.Libro;
import com.uoc.biblioteca.model.Prestamo;
import com.uoc.biblioteca.repository.LibroRepository;
import com.uoc.biblioteca.repository.PrestamoRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

// Arma la lista de libros que dibujan las vistas 3D (estantería del socio y panel del admin).
// Está en un solo lugar para que las dos pantallas cuenten lo mismo.
// Son dos consultas en total: libros con autores y préstamos con libro y socio.
@Component
public class VistaLibros {

    private final LibroRepository libroRepository;
    private final PrestamoRepository prestamoRepository;

    public VistaLibros(LibroRepository libroRepository, PrestamoRepository prestamoRepository) {
        this.libroRepository = libroRepository;
        this.prestamoRepository = prestamoRepository;
    }

    // conDatosDelSocio = true solo para administración: incluye quién tiene cada libro y su teléfono.
    // emailActual sirve para marcar los préstamos que son del propio socio.
    @Transactional(readOnly = true)
    public List<LibroVista> armar(Set<Long> favoritosIds, boolean conDatosDelSocio, String emailActual) {
        LocalDate hoy = LocalDate.now();
        List<Prestamo> todos = prestamoRepository.findAllByOrderByFechaPrestamoAsc();

        // Préstamo activo de cada libro: como vienen ordenados por fecha, el último que no se devolvió.
        Map<Long, Prestamo> activos = new HashMap<>();
        todos.stream().filter(p -> !p.isDevuelto()).forEach(p -> activos.put(p.getLibro().getId(), p));

        // Renglones de la ficha de cada libro (D16): todos sus préstamos, del más viejo al más nuevo.
        Map<Long, List<RenglonFicha>> historial = todos.stream().collect(Collectors.groupingBy(
                p -> p.getLibro().getId(),
                Collectors.mapping(p -> new RenglonFicha(
                        String.valueOf(p.getFechaPrestamo()),
                        String.valueOf(p.getFechaDevolucionPrevista()),
                        RenglonFicha.nombreCorto(p.getUsuario().getNombre()),
                        esDe(p, emailActual),
                        p.isDevuelto()), Collectors.toList())));

        return libroRepository.findAllByOrderByIdAsc().stream()
                .map(l -> {
                    Prestamo p = activos.get(l.getId());
                    PrestamoVista pv = null;
                    if (p != null) {
                        long dias = ChronoUnit.DAYS.between(hoy, p.getFechaDevolucionPrevista());
                        pv = new PrestamoVista(
                                p.getId(),
                                conDatosDelSocio ? p.getUsuario().getNombre() : null,
                                conDatosDelSocio ? p.getUsuario().getEmail() : null,
                                conDatosDelSocio ? p.getUsuario().getTelefono() : null,
                                String.valueOf(p.getFechaPrestamo()),
                                String.valueOf(p.getFechaDevolucionPrevista()),
                                dias,
                                dias < 0,
                                esDe(p, emailActual));
                    }
                    List<String> autores = l.getAutores().stream()
                            .map(Autor::getNombre).sorted().toList();
                    return new LibroVista(l.getId(), l.getTitulo(), autores, l.getAnio(), l.getIsbn(), l.getGenero(), l.getPortadaId(),
                            l.isDisponible(), favoritosIds.contains(l.getId()), pv,
                            historial.getOrDefault(l.getId(), List.of()));
                })
                .toList();
    }

    private static boolean esDe(Prestamo p, String email) {
        return email != null && email.equals(p.getUsuario().getEmail());
    }
}
