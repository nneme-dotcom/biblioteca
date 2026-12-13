package com.uoc.biblioteca.controller;

import com.uoc.biblioteca.model.Libro;
import com.uoc.biblioteca.model.Prestamo;
import com.uoc.biblioteca.model.Usuario;
import com.uoc.biblioteca.repository.LibroRepository;
import com.uoc.biblioteca.repository.UsuarioRepository;
import com.uoc.biblioteca.service.PrestamoService;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

// La zona del socio (/user/...). Solo entra ROLE_USER y siempre trabaja con SUS datos.
@Controller
@RequestMapping("/user")
public class UserController {

    private final UsuarioRepository usuarioRepository;
    private final LibroRepository libroRepository;
    private final PrestamoService prestamoService;

    public UserController(UsuarioRepository usuarioRepository, LibroRepository libroRepository,
                          PrestamoService prestamoService) {
        this.usuarioRepository = usuarioRepository;
        this.libroRepository = libroRepository;
        this.prestamoService = prestamoService;
    }

    // El usuario que inició sesión, a partir del email guardado en la sesión.
    private Usuario actual(Principal principal) {
        return usuarioRepository.findByEmail(principal.getName()).orElseThrow();
    }

    @GetMapping("/prestamos")
    public String misPrestamos(Model model, Principal principal) {
        model.addAttribute("prestamos", prestamoService.prestamosDe(principal.getName()));
        return "user/prestamos";
    }

    // Pide un libro prestado desde el catálogo. Las reglas están en PrestamoService (las comparte con la API).
    @PostMapping("/prestamos/solicitar/{libroId}")
    public String solicitar(@PathVariable Long libroId, Principal principal, RedirectAttributes redirect) {
        try {
            Prestamo p = prestamoService.pedir(principal.getName(), libroId);
            redirect.addFlashAttribute("mensaje", "Listo: te llevás \"" + p.getLibro().getTitulo()
                    + "\". Devolvelo antes del " + p.getFechaDevolucionPrevista() + ".");
            return "redirect:/user/prestamos";
        } catch (ResponseStatusException e) {
            // No existe o ya está prestado: volvemos al catálogo con el motivo.
            redirect.addFlashAttribute("error", e.getReason() + ".");
            return "redirect:/libros";
        }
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
        return "redirect:/libros";
    }
}
