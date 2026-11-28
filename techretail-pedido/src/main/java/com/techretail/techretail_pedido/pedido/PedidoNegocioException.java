package com.techretail.techretail_pedido.pedido;

import org.springframework.http.HttpStatus;

/**
 * Excepcion tipada de negocio o validacion del modulo de pedidos con codigo
 * HTTP explicito alineado al contrato.
 */
public class PedidoNegocioException extends RuntimeException {

    private final HttpStatus status;

    public PedidoNegocioException(HttpStatus status, String mensaje) {
        super(mensaje);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
