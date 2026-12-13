package com.uoc.biblioteca.api;

import com.uoc.biblioteca.api.dto.NuevoPrestamoRequest;
import com.uoc.biblioteca.api.dto.PrestamoDto;
import com.uoc.biblioteca.model.Libro;
import com.uoc.biblioteca.model.Prestamo;
import com.uoc.biblioteca.model.Usuario;
import com.uoc.biblioteca.repository.LibroRepository;
import com.uoc.biblioteca.repository.PrestamoRepository;
import com.uoc.biblioteca.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

// Producto 4: los préstamos del socio por la API. Hace falta un token con ROLE_USER.
// El socio siempre sale del token, nunca de la URL: nadie puede ver ni pedir a nombre de otro.
@RestController
@RequestMapping("/api/prestamos")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Préstamos (token de socio)", description = "Piden un token con ROLE_USER")
public class PrestamoApiController {

    // Los mismos 14 días que en la web (UserController).
    private static final int DIAS_PRESTAMO = 14;

    private final UsuarioRepository usuarioRepository;
    private final LibroRepository libroRepository;
    private final PrestamoRepository prestamoRepository;

    public PrestamoApiController(UsuarioRepository usuarioRepository, LibroRepository libroRepository,
                                 PrestamoRepository prestamoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.libroRepository = libroRepository;
        this.prestamoRepository = prestamoRepository;
    }

    // El socio dueño del token (el "sub" del JWT es su email).
    private Usuario actual(Authentication auth) {
        return usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario ya no existe"));
    }

    @GetMapping("/mis")
    @Transactional(readOnly = true)
    @Operation(summary = "Lista mis préstamos, del más nuevo al más viejo")
    @ApiResponse(responseCode = "200", description = "Préstamos del dueño del token")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido", content = @Content)
    @ApiResponse(responseCode = "403", description = "El token no es de un socio (ROLE_USER)", content = @Content)
    public List<PrestamoDto> misPrestamos(Authentication auth) {
        return prestamoRepository.findByUsuarioOrderByFechaPrestamoDesc(actual(auth)).stream()
                .map(PrestamoDto::de)
                .toList();
    }

    @PostMapping
    @Transactional
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pido un libro prestado", description = "Cuerpo: {\"libroId\": 4}. Hay 14 días para devolverlo.")
    @ApiResponse(responseCode = "201", description = "Préstamo creado")
    @ApiResponse(responseCode = "400", description = "Falta libroId", content = @Content)
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido", content = @Content)
    @ApiResponse(responseCode = "403", description = "El token no es de un socio (ROLE_USER)", content = @Content)
    @ApiResponse(responseCode = "404", description = "No existe el libro", content = @Content)
    @ApiResponse(responseCode = "409", description = "El libro ya está prestado", content = @Content)
    public PrestamoDto pedir(@RequestBody NuevoPrestamoRequest pedido, Authentication auth) {
        if (pedido == null || pedido.libroId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta libroId");
        }
        Libro libro = libroRepository.findById(pedido.libroId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe el libro " + pedido.libroId()));
        if (!libro.isDisponible()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "\"" + libro.getTitulo() + "\" no está disponible ahora");
        }
        Prestamo p = new Prestamo();
        p.setLibro(libro);
        p.setUsuario(actual(auth));
        p.setFechaPrestamo(LocalDate.now());
        p.setFechaDevolucionPrevista(LocalDate.now().plusDays(DIAS_PRESTAMO));
        p.setDevuelto(false);
        prestamoRepository.save(p);
        libro.setDisponible(false);
        return PrestamoDto.de(p);
    }
}
