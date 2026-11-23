package com.techretail.techretail_inventario.inventario;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/** Alta de stock para un producto en una tienda (S16). */
public record InventarioRequest(

        @NotNull
        @Positive
        Long idProducto,

        @NotNull
        @Positive
        Long idTienda,

        @NotNull
        @PositiveOrZero
        Integer stock,

        @NotNull
        @PositiveOrZero
        Integer stockMinimo) {
}
