package com.uoc.biblioteca.api;

import com.uoc.biblioteca.api.dto.LoginRequest;
import com.uoc.biblioteca.api.dto.TokenResponse;
import com.uoc.biblioteca.api.dto.UsuarioDto;
import com.uoc.biblioteca.repository.UsuarioRepository;
import com.uoc.biblioteca.security.TokenService;
import com.uoc.biblioteca.security.UsuarioDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Producto 4: el login de la API. En vez de una cookie de sesión, devuelve un token JWT.
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Pedir un token y ver de quién es")
public class AuthApiController {

    private final AuthenticationProvider credenciales;
    private final TokenService tokenService;
    private final UsuarioRepository usuarioRepository;

    public AuthApiController(UsuarioDetailsService usuarioDetailsService, PasswordEncoder passwordEncoder,
                             TokenService tokenService, UsuarioRepository usuarioRepository) {
        // Comprueba email y contraseña igual que el formulario web: mismo servicio de usuarios y BCrypt.
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(usuarioDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        this.credenciales = provider;
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
    }

    @PostMapping("/login")
    @Operation(summary = "Inicia sesión y devuelve un token JWT",
            description = "Cuentas de prueba: admin@biblioteca.com / admin123 (ADMIN) y "
                    + "lucia.fernandez@example.com / usuario123 (USER). "
                    + "Copiá el token en el botón Authorize para probar las rutas protegidas.")
    @ApiResponse(responseCode = "200", description = "Credenciales correctas: devuelve el token")
    @ApiResponse(responseCode = "401", description = "Email o contraseña incorrectos, o cuenta desactivada", content = @Content)
    public TokenResponse login(@RequestBody LoginRequest login) {
        if (login == null || login.email() == null || login.password() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Faltan email o password");
        }
        try {
            Authentication auth = credenciales.authenticate(
                    new UsernamePasswordAuthenticationToken(login.email(), login.password()));
            UserDetails usuario = (UserDetails) auth.getPrincipal();
            return new TokenResponse(tokenService.generar(usuario), "Bearer", tokenService.segundosDeVida(),
                    usuario.getUsername(), tokenService.roles(usuario));
        } catch (AuthenticationException e) {
            // No decimos si falló el email o la contraseña: así no se pueden adivinar cuentas.
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales incorrectas");
        }
    }

    @GetMapping("/yo")
    @Transactional(readOnly = true)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Devuelve los datos del dueño del token (cualquier rol)")
    @ApiResponse(responseCode = "200", description = "Token válido")
    @ApiResponse(responseCode = "401", description = "Sin token, caducado o con firma incorrecta", content = @Content)
    public UsuarioDto yo(Authentication auth) {
        return usuarioRepository.findByEmail(auth.getName())
                .map(UsuarioDto::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario ya no existe"));
    }
}
