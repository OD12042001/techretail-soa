package com.techretail.techretail_cliente.cliente;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de alta y actualizacion de un cliente (S13, contrato alineado a la
 * V1 y al Avance2).
 *
 * <p>{@code estado} es opcional: en el alta vale {@code ACTIVO}; en la
 * actualizacion, {@code INACTIVO} es la baja logica. El resto de campos
 * replica las columnas {@code NOT NULL} de la V1.</p>
 */
public record ClienteRequest(

        @NotBlank
        @Size(max = 120)
        String nombres,

        @NotBlank
        @Pattern(regexp = "(?i)DNI|RUC|CE", message = "debe ser DNI, RUC o CE")
        String tipoDocumento,

        @NotBlank
        @Size(max = 20)
        String numeroDocumento,

        @NotBlank
        @Email
        @Size(max = 120)
        String email,

        @Size(max = 20)
        String telefono,

        @Size(max = 200)
        String direccion,

        @Size(max = 60)
        String ciudad,

        @Pattern(regexp = "(?i)ACTIVO|INACTIVO", message = "debe ser ACTIVO o INACTIVO")
        String estado) {
}
