package com.techretail.techretail_autenticacion.usuario;

/**
 * La cuenta pedida no existe. El handler responde {@code 404} con el sobre de
 * error comun, sin revelar detalles internos.
 */
public class UsuarioNoEncontradoException extends RuntimeException {

    public UsuarioNoEncontradoException(Long id) {
        super("Usuario no encontrado: " + id);
    }
}
