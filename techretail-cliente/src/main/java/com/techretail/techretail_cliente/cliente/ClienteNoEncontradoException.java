package com.techretail.techretail_cliente.cliente;

/** Un cliente inexistente responde {@code 404}, nunca un {@code 500}. */
public class ClienteNoEncontradoException extends RuntimeException {

    public ClienteNoEncontradoException(Long id) {
        super("No existe el cliente " + id);
    }
}
