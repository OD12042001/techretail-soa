package com.techretail.techretail_pago.pago;

/** El pago solicitado no existe. */
public class PagoNoEncontradoException extends RuntimeException {

    public PagoNoEncontradoException(Long id) {
        super("No existe el pago " + id);
    }
}
