package com.techretail.techretail_facturacion_sunat.facturacion;

/**
 * La peticion SOAP no cumple el contrato: {@code ruc} de 11 digitos,
 * {@code monto} positivo y {@code descripcion} no vacia. Se traduce a un SOAP
 * Fault de cliente con el detalle del campo invalido.
 */
public class FacturaRequestInvalidaException extends RuntimeException {

    public FacturaRequestInvalidaException(String mensaje) {
        super(mensaje);
    }
}
