package com.techretail.techretail_pedido.pedido;

import java.util.Arrays;
import java.util.Optional;

/**
 * Catalogo cerrado de estados del pedido en TechRetail (D2, D9, D11, P5).
 */
public enum EstadoPedido {
    PENDIENTE,
    CONFIRMADO,
    PAGADO,
    PAGO_RECHAZADO,
    FACTURACION_PENDIENTE,
    FACTURADO,
    CANCELADO,
    DEVUELTO;

    public static Optional<EstadoPedido> desde(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String limpio = texto.trim().toUpperCase();
        return Arrays.stream(values())
                .filter(estado -> estado.name().equals(limpio))
                .findFirst();
    }
}
