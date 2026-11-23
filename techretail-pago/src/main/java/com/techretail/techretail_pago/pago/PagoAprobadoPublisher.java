package com.techretail.techretail_pago.pago;

import java.math.BigDecimal;

/**
 * Punto de extension para publicar {@code pago.aprobado} cuando exista el
 * broker (P4, D8). En P3 la implementacion por defecto no publica nada, de modo
 * que la suite corre sin RabbitMQ.
 */
public interface PagoAprobadoPublisher {

    void publicar(EventoPagoAprobado evento);

    /** Datos minimos del evento; nunca incluye datos de la tarjeta. */
    record EventoPagoAprobado(Long idPago, Long idPedido, BigDecimal monto, String referencia) {
    }
}
