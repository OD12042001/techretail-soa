package com.techretail.techretail_pago.pago;

import java.math.BigDecimal;

/**
 * Punto de extension para publicar {@code pago.aprobado} (D8).
 *
 * <p>Desde P4 la implementacion es {@link RabbitPagoAprobadoPublisher}, que
 * publica en RabbitMQ. La interfaz se mantiene para que el servicio de pago no
 * dependa del broker en las pruebas.</p>
 */
public interface PagoAprobadoPublisher {

    void publicar(EventoPagoAprobado evento);

    /** Datos minimos del evento; nunca incluye datos de la tarjeta. */
    record EventoPagoAprobado(Long idPago, Long idPedido, BigDecimal monto, String referencia, Long idCliente) {
    }
}
