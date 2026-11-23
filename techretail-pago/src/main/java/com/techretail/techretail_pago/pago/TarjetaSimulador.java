package com.techretail.techretail_pago.pago;

import java.math.BigDecimal;

/**
 * Simulador determinista de la pasarela (D6).
 *
 * <p>La regla vive en un unico lugar para que el contrato congelado y las
 * pruebas no puedan divergir:</p>
 *
 * <ul>
 *   <li>tarjeta terminada en {@code 0000} → {@link Pago#APROBADO};</li>
 *   <li>tarjeta terminada en {@code 0001} → {@link Pago#RECHAZADO};</li>
 *   <li>cualquier otra → {@link Pago#APROBADO}.</li>
 * </ul>
 */
public final class TarjetaSimulador {

    private TarjetaSimulador() {
    }

    public static String estado(String ultimos4) {
        if (ultimos4 == null || ultimos4.length() < 4) {
            return Pago.RECHAZADO;
        }
        return "0001".equals(ultimos4) ? Pago.RECHAZADO : Pago.APROBADO;
    }

    /** Un monto nulo o no positivo nunca se cobra. */
    public static boolean montoValido(BigDecimal monto) {
        return monto != null && monto.signum() > 0;
    }
}
