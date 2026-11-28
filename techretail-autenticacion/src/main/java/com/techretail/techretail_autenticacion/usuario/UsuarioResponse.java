package com.techretail.techretail_autenticacion.usuario;

/**
 * Salida de {@code GET /api/usuarios} y {@code PUT /api/usuarios/{id}/rol}.
 *
 * <p>Nunca incluye el hash de la contrasena. {@code idCliente} viaja como
 * {@code null} cuando la cuenta no representa a un cliente de negocio.</p>
 */
public record UsuarioResponse(

        Long idUsuario,

        String usuario,

        String nombre,

        String rol,

        String estado,

        Long idCliente) {
}
