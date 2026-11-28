package com.techretail.techretail_notificacion.notificacion;

/** La notificacion solicitada no existe. */
public class NotificacionNoEncontradaException extends RuntimeException {

    public NotificacionNoEncontradaException(Long id) {
        super("No existe la notificacion " + id);
    }
}
