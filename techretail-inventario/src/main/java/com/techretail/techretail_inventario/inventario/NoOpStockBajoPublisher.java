package com.techretail.techretail_inventario.inventario;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementacion por defecto sin broker. Deja el punto de extension listo
 * para P4 y permite que la suite corra sin RabbitMQ.
 */
@Component
public class NoOpStockBajoPublisher implements StockBajoPublisher {

    private static final Logger log = LoggerFactory.getLogger(NoOpStockBajoPublisher.class);

    @Override
    public void publicar(EventoStockBajo evento) {
        log.info("stock.bajo (sin broker todavia): producto={} tienda={} stock={} minimo={}",
                evento.idProducto(), evento.idTienda(), evento.stockActual(), evento.stockMinimo());
    }
}
