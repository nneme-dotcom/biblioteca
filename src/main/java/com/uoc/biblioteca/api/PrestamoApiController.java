package com.uoc.biblioteca.api;

import com.uoc.biblioteca.api.dto.NuevoPrestamoRequest;
import com.uoc.biblioteca.api.dto.PrestamoDto;
import com.uoc.biblioteca.service.PrestamoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Producto 4: los préstamos del socio por la API. Hace falta un token con ROLE_USER.
// El socio siempre sale del token, nunca de la URL: nadie puede ver ni pedir a nombre de otro.
// Las reglas (14 días, libro disponible) están en PrestamoService, las mismas que usa la web.
@RestController
@RequestMapping("/api/prestamos")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Préstamos (token de socio)", description = "Piden un token con ROLE_USER")
public class PrestamoApiController {

    private final PrestamoService prestamoService;

    public PrestamoApiController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @GetMapping("/mis")
    @Operation(summary = "Lista mis préstamos, del más nuevo al más viejo")
    @ApiResponse(responseCode = "200", description = "Préstamos del dueño del token")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido", content = @Content)
    @ApiResponse(responseCode = "403", description = "El token no es de un socio (ROLE_USER)", content = @Content)
    public List<PrestamoDto> misPrestamos(Authentication auth) {
        // "auth.getName()" es el "sub" del JWT: el email del socio.
        return prestamoService.prestamosDe(auth.getName()).stream()
                .map(PrestamoDto::de)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pido un libro prestado",
            description = "Cuerpo: {\"libroId\": 4}. Hay " + PrestamoService.DIAS_PRESTAMO + " días para devolverlo.")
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
        return PrestamoDto.de(prestamoService.pedir(auth.getName(), pedido.libroId()));
    }
}
