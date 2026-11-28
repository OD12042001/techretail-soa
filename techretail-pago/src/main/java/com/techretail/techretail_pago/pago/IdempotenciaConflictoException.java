package com.techretail.techretail_pago.pago;

/**
 * Se reutilizo una clave de idempotencia con otro pedido o con otro monto. La
 * clave identifica un intento de cobro: repetirla con datos distintos es un
 * conflicto, no un reintento.
 */
public class IdempotenciaConflictoException extends RuntimeException {

    public IdempotenciaConflictoException(String clave) {
        super("La clave de idempotencia " + clave + " ya se uso con otros datos de pago");
    }
}
