package com.uoc.biblioteca.service;

import com.uoc.biblioteca.model.Libro;
import com.uoc.biblioteca.model.Prestamo;
import com.uoc.biblioteca.model.Usuario;
import com.uoc.biblioteca.repository.LibroRepository;
import com.uoc.biblioteca.repository.PrestamoRepository;
import com.uoc.biblioteca.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

// Producto 4: las reglas de los préstamos en un solo lugar.
// Las usan la web (UserController) y la API (PrestamoApiController), así no se repiten
// y si cambia una regla (por ejemplo, los días de préstamo) se cambia una sola vez.
@Service
public class PrestamoService {

    // Cuántos días tiene el socio para devolver un libro.
    public static final int DIAS_PRESTAMO = 14;

    private final UsuarioRepository usuarioRepository;
    private final LibroRepository libroRepository;
    private final PrestamoRepository prestamoRepository;

    public PrestamoService(UsuarioRepository usuarioRepository, LibroRepository libroRepository,
                           PrestamoRepository prestamoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.libroRepository = libroRepository;
        this.prestamoRepository = prestamoRepository;
    }

    // Los préstamos de un socio, del más nuevo al más viejo.
    @Transactional(readOnly = true)
    public List<Prestamo> prestamosDe(String email) {
        return prestamoRepository.findByUsuarioOrderByFechaPrestamoDesc(socio(email));
    }

    // El socio se lleva un libro. Si el libro no existe: 404; si ya está prestado: 409.
    // La web muestra el motivo como aviso y la API lo devuelve en el JSON del error.
    @Transactional
    public Prestamo pedir(String email, Long libroId) {
        Libro libro = libroRepository.findById(libroId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el libro " + libroId));
        if (!libro.isDisponible()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "\"" + libro.getTitulo() + "\" no está disponible ahora");
        }
        Prestamo p = new Prestamo();
        p.setLibro(libro);
        p.setUsuario(socio(email));
        p.setFechaPrestamo(LocalDate.now());
        p.setFechaDevolucionPrevista(LocalDate.now().plusDays(DIAS_PRESTAMO));
        p.setDevuelto(false);
        libro.setDisponible(false);
        return prestamoRepository.save(p);
    }

    private Usuario socio(String email) {
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario ya no existe"));
    }
}
