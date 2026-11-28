package com.techretail.techretail_pedido.integracion;

/**
 * Fallo de comunicacion o SOAP Fault al emitir comprobante en Facturacion.
 */
public class FacturacionException extends RuntimeException {

    public FacturacionException(String mensaje) {
        super(mensaje);
    }

    public FacturacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
