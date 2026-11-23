package com.techretail.techretail_pago.pago;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementacion por defecto sin broker. Deja el punto de extension listo para
 * P4 y permite que la suite corra sin RabbitMQ.
 */
@Component
public class NoOpPagoAprobadoPublisher implements PagoAprobadoPublisher {

    private static final Logger log = LoggerFactory.getLogger(NoOpPagoAprobadoPublisher.class);

    @Override
    public void publicar(EventoPagoAprobado evento) {
        log.info("pago.aprobado (sin broker todavia): pago={} pedido={} monto={} referencia={}",
                evento.idPago(), evento.idPedido(), evento.monto(), evento.referencia());
    }
}
