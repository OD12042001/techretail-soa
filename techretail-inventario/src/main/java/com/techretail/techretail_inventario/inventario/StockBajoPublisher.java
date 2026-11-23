package com.techretail.techretail_inventario.inventario;

/**
 * Punto de publicacion del evento {@code stock.bajo} (S19).
 *
 * <p>En P2 la implementacion por defecto es un no-op: no hay broker en la
 * suite ni en esta fase. En P4 se reemplaza por un publicador RabbitMQ sobre
 * el exchange {@code techretail.eventos} sin tocar el servicio. Los tests
 * pueden mockear esta interfaz para verificar la publicacion.</p>
 */
public interface StockBajoPublisher {

    void publicar(EventoStockBajo evento);

    record EventoStockBajo(Long idProducto, Long idTienda, int stockActual, int stockMinimo) {
    }
}
