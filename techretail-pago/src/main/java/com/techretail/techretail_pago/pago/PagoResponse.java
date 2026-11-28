package com.techretail.techretail_pago.pago;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Salida publica de un pago. Nunca incluye PAN, vencimiento, CVV ni titular:
 * solo los ultimos cuatro digitos y la referencia generada.
 */
public record PagoResponse(
        Long id,
        Long idPedido,
        String estado,
        BigDecimal monto,
        String referencia,
        String ultimos4,
        LocalDateTime fechaPago) {
}
