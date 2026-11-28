package com.techretail.techretail_inventario.inventario;

import java.time.LocalDateTime;

/** Alerta de stock bajo devuelta por {@code GET /api/inventario/alertas}. */
public record AlertaResponse(

        Long idAlerta,

        Long idProducto,

        Long idTienda,

        int stockActual,

        String estado,

        LocalDateTime fecha) {
}
