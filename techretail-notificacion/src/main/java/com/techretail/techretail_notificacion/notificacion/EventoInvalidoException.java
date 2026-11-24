package com.techretail.techretail_notificacion.notificacion;

/** El sobre o el payload de un evento no cumplen el contrato (S39). */
public class EventoInvalidoException extends RuntimeException {

    public EventoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
