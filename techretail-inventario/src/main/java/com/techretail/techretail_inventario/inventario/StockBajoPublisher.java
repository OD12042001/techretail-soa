package com.techretail.techretail_inventario.inventario;

/**
 * Punto de publicacion del evento {@code stock.bajo} (S19, S35).
 *
 * <p>Desde P4 la implementacion es {@link RabbitStockBajoPublisher}, que
 * publica en el exchange {@code techretail.eventos} sin tocar el servicio. Los
 * tests pueden mockear esta interfaz para verificar la publicacion sin
 * broker.</p>
 */
public interface StockBajoPublisher {

    void publicar(EventoStockBajo evento);

    record EventoStockBajo(Long idProducto, Long idTienda, int stockActual, int stockMinimo) {
    }
}
