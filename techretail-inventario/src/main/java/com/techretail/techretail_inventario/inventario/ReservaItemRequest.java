package com.techretail.techretail_inventario.inventario;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Un producto/tienda de la reserva con su cantidad. */
public record ReservaItemRequest(

        @NotNull
        @Positive
        Long idProducto,

        @NotNull
        @Positive
        Long idTienda,

        @NotNull
        @Positive
        Integer cantidad) {
}
