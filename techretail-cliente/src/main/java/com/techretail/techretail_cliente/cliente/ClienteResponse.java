package com.techretail.techretail_cliente.cliente;

import java.time.LocalDateTime;

/** Salida publica de un cliente; {@code idCliente} es el claim que viaja en el JWT. */
public record ClienteResponse(

        Long idCliente,

        String nombres,

        String tipoDocumento,

        String numeroDocumento,

        String email,

        String telefono,

        String direccion,

        String ciudad,

        String estado,

        LocalDateTime fechaRegistro) {
}
