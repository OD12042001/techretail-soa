package com.techretail.techretail_pago.pago;

/**
 * El portador no puede operar sobre el recurso: un CLIENTE sin claim
 * {@code idCliente} o con un pago ajeno recibe {@code 403} (D5).
 */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
