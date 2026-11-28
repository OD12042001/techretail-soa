package com.techretail.techretail_notificacion.notificacion;

/** El portador no puede acceder al recurso solicitado. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
