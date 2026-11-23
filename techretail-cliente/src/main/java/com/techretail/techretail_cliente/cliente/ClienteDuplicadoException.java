package com.techretail.techretail_cliente.cliente;

/**
 * Un email o documento ya registrado responde {@code 409} (S13).
 *
 * <p>El servicio lo detecta antes de insertar; si dos altas simultaneas pasan
 * la comprobacion, la restriccion unica de la V1 decide y el manejador de
 * errores traduce {@code DataIntegrityViolationException} al mismo 409.</p>
 */
public class ClienteDuplicadoException extends RuntimeException {

    private final String campo;

    public ClienteDuplicadoException(String campo, String valor) {
        super("Ya existe un cliente con el mismo " + campo + ": " + valor);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
