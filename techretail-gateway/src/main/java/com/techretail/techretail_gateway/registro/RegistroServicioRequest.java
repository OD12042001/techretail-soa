package com.techretail.techretail_gateway.registro;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Solicitud de publicacion o actualizacion de un servicio en el registro UDDI (D10).
 */
public record RegistroServicioRequest(
        @NotBlank(message = "es obligatorio")
        @Size(max = 60, message = "no puede superar 60 caracteres")
        String nombre,

        @NotBlank(message = "es obligatoria")
        @Size(max = 200, message = "no puede superar 200 caracteres")
        String url,

        @Size(max = 200, message = "no puede superar 200 caracteres")
        String descripcion,

        @Size(max = 10, message = "no puede superar 10 caracteres")
        String protocolo,

        @Size(max = 10, message = "no puede superar 10 caracteres")
        String formato,

        @Size(max = 200, message = "no puede superar 200 caracteres")
        String wsdl,

        @Size(max = 10, message = "no puede superar 10 caracteres")
        String version,

        @Size(max = 15, message = "no puede superar 15 caracteres")
        String estado) {
}
