package com.uoc.biblioteca.api.dto;

import com.uoc.biblioteca.model.Rol;
import com.uoc.biblioteca.model.Usuario;

import java.time.LocalDate;
import java.util.List;

// Un usuario sin la contraseña: el hash nunca sale por la API.
public record UsuarioDto(Long id, String nombre, String email, String telefono, LocalDate fechaAlta,
                         boolean activo, List<String> roles) {

    public static UsuarioDto de(Usuario u) {
        List<String> roles = u.getRoles().stream().map(Rol::getNombre).sorted().toList();
        return new UsuarioDto(u.getId(), u.getNombre(), u.getEmail(), u.getTelefono(), u.getFechaAlta(),
                !Boolean.FALSE.equals(u.getActivo()), roles);
    }
}
