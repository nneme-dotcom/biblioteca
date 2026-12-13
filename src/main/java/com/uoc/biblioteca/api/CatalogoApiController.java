package com.uoc.biblioteca.api;

import com.uoc.biblioteca.api.dto.AutorDto;
import com.uoc.biblioteca.api.dto.LibroDto;
import com.uoc.biblioteca.repository.AutorRepository;
import com.uoc.biblioteca.repository.LibroRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Producto 4: la parte pública de la API. Cualquiera puede consultar el catálogo sin token.
// @RestController hace que lo que devolvemos salga como JSON en lugar de buscar una vista.
@RestController
@RequestMapping("/api")
@Tag(name = "Catálogo (público)", description = "Consultas abiertas, no piden token")
public class CatalogoApiController {

    private final LibroRepository libroRepository;
    private final AutorRepository autorRepository;

    public CatalogoApiController(LibroRepository libroRepository, AutorRepository autorRepository) {
        this.libroRepository = libroRepository;
        this.autorRepository = autorRepository;
    }

    @GetMapping("/libros")
    @Transactional(readOnly = true)
    @Operation(summary = "Lista los libros del catálogo",
            description = "Con ?disponible=true devuelve solo los que están en la estantería.")
    public List<LibroDto> libros(
            @Parameter(description = "Filtra por disponibilidad (opcional)")
            @RequestParam(required = false) Boolean disponible) {
        return libroRepository.findAll(Sort.by("titulo")).stream()
                .filter(l -> disponible == null || l.isDisponible() == disponible)
                .map(LibroDto::de)
                .toList();
    }

    @GetMapping("/libros/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Devuelve un libro por su id")
    @ApiResponse(responseCode = "200", description = "El libro existe")
    @ApiResponse(responseCode = "404", description = "No hay ningún libro con ese id", content = @Content)
    public LibroDto libro(@PathVariable Long id) {
        return libroRepository.findById(id)
                .map(LibroDto::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el libro " + id));
    }

    @GetMapping("/autores")
    @Transactional(readOnly = true)
    @Operation(summary = "Lista los autores con los títulos que escribieron")
    public List<AutorDto> autores() {
        return autorRepository.findAll(Sort.by("nombre")).stream()
                .map(AutorDto::de)
                .toList();
    }
}
