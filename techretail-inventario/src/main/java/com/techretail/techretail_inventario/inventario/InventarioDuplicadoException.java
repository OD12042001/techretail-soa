package com.techretail.techretail_inventario.inventario;

/** Ya existe stock para el par producto/tienda: {@code 409} (S16). */
public class InventarioDuplicadoException extends RuntimeException {

    public InventarioDuplicadoException(Long idProducto, Long idTienda) {
        super("Ya existe inventario para el producto " + idProducto + " en la tienda " + idTienda);
    }
}
