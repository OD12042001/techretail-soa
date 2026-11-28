package com.techretail.techretail_inventario.inventario;

/** Reserva inexistente: {@code 404}. */
public class ReservaNoEncontradaException extends RuntimeException {

    public ReservaNoEncontradaException(Long idReserva) {
        super("No existe la reserva " + idReserva);
    }
}
