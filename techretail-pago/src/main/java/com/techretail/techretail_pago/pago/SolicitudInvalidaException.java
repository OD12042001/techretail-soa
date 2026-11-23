package com.techretail.techretail_pago.pago;

/** Peticion mal formada que no cubre Bean Validation (por ejemplo una clave de idempotencia enorme). */
public class SolicitudInvalidaException extends RuntimeException {

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
