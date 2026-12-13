package com.uoc.biblioteca.api;

import com.uoc.biblioteca.api.dto.UsuarioDto;
import com.uoc.biblioteca.repository.UsuarioRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// Producto 4: datos de los socios, solo para administración (token con ROLE_ADMIN).
@RestController
@RequestMapping("/api/usuarios")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Usuarios (token de admin)", description = "Piden un token con ROLE_ADMIN")
public class UsuarioApiController {

    private final UsuarioRepository usuarioRepository;

    public UsuarioApiController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(summary = "Lista todos los usuarios con sus roles (sin contraseñas)")
    @ApiResponse(responseCode = "200", description = "Listado de usuarios")
    @ApiResponse(responseCode = "401", description = "Sin token o token no válido", content = @Content)
    @ApiResponse(responseCode = "403", description = "El token no es de administración (ROLE_ADMIN)", content = @Content)
    public List<UsuarioDto> usuarios() {
        return usuarioRepository.findAll(Sort.by("nombre")).stream()
                .map(UsuarioDto::de)
                .toList();
    }
}
