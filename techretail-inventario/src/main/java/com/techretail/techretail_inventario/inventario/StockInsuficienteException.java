package com.techretail.techretail_inventario.inventario;

import java.util.List;

/**
 * No hay disponible suficiente para completar la reserva (S17).
 *
 * <p>El mensaje incluye el codigo estable {@code STOCK_INSUFICIENTE} y la lista
 * de productos afectados; el sobre de error comun no tiene campo
 * {@code codigo}, asi que el codigo viaja en {@code message}.</p>
 */
public class StockInsuficienteException extends RuntimeException {

    private final List<Long> idProductos;

    public StockInsuficienteException(List<Long> idProductos) {
        super("STOCK_INSUFICIENTE: sin disponible para los productos " + idProductos);
        this.idProductos = List.copyOf(idProductos);
    }

    public List<Long> getIdProductos() {
        return idProductos;
    }
}
