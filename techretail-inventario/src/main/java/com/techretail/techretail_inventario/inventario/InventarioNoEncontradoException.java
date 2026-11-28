package com.techretail.techretail_inventario.inventario;

/** No existe stock para el par producto/tienda. */
public class InventarioNoEncontradoException extends RuntimeException {

    public InventarioNoEncontradoException(Long idProducto, Long idTienda) {
        super("No existe inventario para el producto " + idProducto + " en la tienda " + idTienda);
    }
}
