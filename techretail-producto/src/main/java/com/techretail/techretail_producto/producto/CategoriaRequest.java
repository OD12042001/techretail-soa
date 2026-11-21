package com.techretail.techretail_producto.producto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/productos/categorias. */
public record CategoriaRequest(
        @NotBlank @Size(max = 100)
        @Pattern(regexp = "^[^\\x00]*$", message = "no puede contener caracteres nulos")
        String nombre,
        @Size(max = 255)
        @Pattern(regexp = "^[^\\x00]*$", message = "no puede contener caracteres nulos")
        String descripcion) {
}
