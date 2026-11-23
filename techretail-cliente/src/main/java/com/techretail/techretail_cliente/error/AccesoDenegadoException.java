package com.techretail.techretail_cliente.error;

/**
 * Un CLIENTE autenticado intenta leer un cliente que no le pertenece, o su
 * token no trae el claim {@code idCliente}: {@code 403} (S14).
 */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
