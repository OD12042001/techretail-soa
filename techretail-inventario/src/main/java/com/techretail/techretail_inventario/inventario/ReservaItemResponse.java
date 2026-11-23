package com.techretail.techretail_inventario.inventario;

/** Item devuelto en la reserva. */
public record ReservaItemResponse(

        Long idProducto,

        Long idTienda,

        int cantidad) {
}
