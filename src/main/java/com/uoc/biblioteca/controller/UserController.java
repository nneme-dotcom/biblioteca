package com.uoc.biblioteca.controller;

import com.uoc.biblioteca.dto.RenglonFicha;
import com.uoc.biblioteca.model.Libro;
import com.uoc.biblioteca.model.Prestamo;
import com.uoc.biblioteca.model.Usuario;
import com.uoc.biblioteca.repository.LibroRepository;
import com.uoc.biblioteca.repository.PrestamoRepository;
import com.uoc.biblioteca.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Map;

// La zona del socio (/user/...). Solo entra ROLE_USER y siempre trabaja con SUS datos.
@Controller
@RequestMapping("/user")
public class UserController {

    // Cuántos días tiene el socio para devolver un libro.
    private static final int DIAS_PRESTAMO = 14;

    private final UsuarioRepository usuarioRepository;
    private final LibroRepository libroRepository;
    private final PrestamoRepository prestamoRepository;

    public UserController(UsuarioRepository usuarioRepository, LibroRepository libroRepository,
                          PrestamoRepository prestamoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.libroRepository = libroRepository;
        this.prestamoRepository = prestamoRepository;
    }

    // El usuario que inició sesión, a partir del email guardado en la sesión.
    private Usuario actual(Principal principal) {
        return usuarioRepository.findByEmail(principal.getName()).orElseThrow();
    }

    @GetMapping("/prestamos")
    public String misPrestamos(Model model, Principal principal) {
        model.addAttribute("prestamos", prestamoRepository.findByUsuarioOrderByFechaPrestamoDesc(actual(principal)));
        return "user/prestamos";
    }

    // Pide un libro prestado desde el catálogo.
    @PostMapping("/prestamos/solicitar/{libroId}")
    @Transactional
    public String solicitar(@PathVariable Long libroId, Principal principal, RedirectAttributes redirect) {
        Libro libro = libroRepository.findById(libroId).orElseThrow();
        if (!libro.isDisponible()) {
            redirect.addFlashAttribute("error", "\"" + libro.getTitulo() + "\" no está disponible ahora.");
            return "redirect:/libros?vista=tabla";
        }
        Prestamo p = new Prestamo();
        p.setLibro(libro);
        p.setUsuario(actual(principal));
        p.setFechaPrestamo(LocalDate.now());
        p.setFechaDevolucionPrevista(LocalDate.now().plusDays(DIAS_PRESTAMO));
        p.setDevuelto(false);
        prestamoRepository.save(p);
        libro.setDisponible(false);
        redirect.addFlashAttribute("mensaje", "Listo: te llevás \"" + libro.getTitulo() + "\". Devolvelo antes del "
                + p.getFechaDevolucionPrevista() + ".");
        return "redirect:/user/prestamos";
    }

    @GetMapping("/favoritos")
    public String favoritos(Model model, Principal principal) {
        model.addAttribute("favoritos", actual(principal).getFavoritos());
        return "user/favoritos";
    }

    // Marca o desmarca un libro como favorito (como un interruptor).
    @PostMapping("/favoritos/{libroId}")
    @Transactional
    public String alternarFavorito(@PathVariable Long libroId, Principal principal) {
        Usuario u = actual(principal);
        Libro libro = libroRepository.findById(libroId).orElseThrow();
        if (!u.getFavoritos().remove(libro)) {
            u.getFavoritos().add(libro);
        }
        return "redirect:/libros?vista=tabla";
    }

    // --- Rutas JSON para la vista cinematográfica (se usan sin recargar la página) ---

    // Pide un libro prestado y contesta con la fecha de devolución.
    @PostMapping("/api/prestamos/{libroId}")
    @ResponseBody
    @Transactional
    public ResponseEntity<Map<String, Object>> solicitarApi(@PathVariable Long libroId, Principal principal) {
        Libro libro = libroRepository.findById(libroId).orElse(null);
        if (libro == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("ok", false, "mensaje", "Ese libro no existe."));
        }
        if (!libro.isDisponible()) {
            // 409: alguien se lo llevó mientras tanto. La estantería muestra el mensaje.
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("ok", false, "mensaje", "Ese libro ya no está disponible."));
        }
        Usuario socio = actual(principal);
        Prestamo p = new Prestamo();
        p.setLibro(libro);
        p.setUsuario(socio);
        p.setFechaPrestamo(LocalDate.now());
        p.setFechaDevolucionPrevista(LocalDate.now().plusDays(DIAS_PRESTAMO));
        p.setDevuelto(false);
        prestamoRepository.save(p);
        libro.setDisponible(false);
        // "socio" va como en la ficha (inicial y apellido) para escribir el renglón nuevo.
        return ResponseEntity.ok(Map.of("ok", true,
                "fechaPrestamo", String.valueOf(p.getFechaPrestamo()),
                "fechaDevolucion", String.valueOf(p.getFechaDevolucionPrevista()),
                "diasRestantes", DIAS_PRESTAMO,
                "socio", RenglonFicha.nombreCorto(socio.getNombre())));
    }

    // Marca o desmarca un favorito y contesta cómo quedó.
    @PostMapping("/api/favoritos/{libroId}")
    @ResponseBody
    @Transactional
    public Map<String, Object> alternarFavoritoApi(@PathVariable Long libroId, Principal principal) {
        Usuario u = actual(principal);
        Libro libro = libroRepository.findById(libroId).orElseThrow();
        boolean ahora = !u.getFavoritos().remove(libro);
        if (ahora) {
            u.getFavoritos().add(libro);
        }
        return Map.of("favorito", ahora);
    }
}
