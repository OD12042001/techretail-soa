package com.techretail.techretail_autenticacion.security;

/**
 * Nombres de los claims definidos en el contrato JWT de TechRetail
 * (Avance2, seccion 8.2).
 */
public final class JwtClaims {

    public static final String ROL = "rol";
    public static final String ID_USUARIO = "idUsuario";
    public static final String ID_CLIENTE = "idCliente";

    private JwtClaims() {
    }
}
