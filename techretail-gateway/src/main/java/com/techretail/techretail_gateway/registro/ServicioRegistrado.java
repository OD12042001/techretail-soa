package com.techretail.techretail_gateway.registro;

import java.time.LocalDateTime;

/**
 * Entrada del catalogo de descubrimiento de servicios UDDI-like (D10, P6).
 */
public record ServicioRegistrado(
        Long id,
        String nombre,
        String url,
        String descripcion,
        String protocolo,
        String formato,
        String wsdl,
        String version,
        String estado,
        LocalDateTime fechaRegistro) {
}
