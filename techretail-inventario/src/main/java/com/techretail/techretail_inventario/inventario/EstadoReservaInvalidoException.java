package com.techretail.techretail_inventario.inventario;

/** Transicion de estado invalida de una reserva: {@code 409} (S18). */
public class EstadoReservaInvalidoException extends RuntimeException {

    public EstadoReservaInvalidoException(String mensaje) {
        super(mensaje);
    }
}
