package com.uoc.biblioteca.dto;

// Un renglón de la ficha de préstamo de cartulina (D16): un préstamo del libro, devuelto o no.
// Del socio va solo la inicial y el apellido ("L. Fernández"): nada de email ni teléfono.
public record RenglonFicha(
        String fechaPrestamo,
        String fechaDevolucion,
        String socio,
        boolean propio,
        boolean devuelto) {

    // "Lucía Fernández" → "L. Fernández". Con un solo nombre, queda tal cual.
    public static String nombreCorto(String nombre) {
        if (nombre == null || nombre.isBlank()) return "—";
        String[] partes = nombre.trim().split("\\s+");
        if (partes.length == 1) return partes[0];
        return partes[0].charAt(0) + ". " + partes[partes.length - 1];
    }
}
