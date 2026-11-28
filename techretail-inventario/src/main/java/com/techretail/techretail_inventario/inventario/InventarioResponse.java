package com.techretail.techretail_inventario.inventario;

/** Stock visible de un producto en una tienda; el disponible se calcula. */
public record InventarioResponse(

        Long idProducto,

        Long idTienda,

        int stock,

        int stockReservado,

        int stockDisponible,

        int stockMinimo) {
}
