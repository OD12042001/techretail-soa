package com.techretail.techretail_gateway.facturacion;

import java.math.BigDecimal;

/**
 * Respuesta JSON transformada desde el sobre SOAP {@code FacturaResponse}.
 */
public record BoletaFacturacionResponse(
        String numeroFactura,
        String estado,
        String fechaEmision,
        String ruc,
        BigDecimal monto,
        Long idPedido) {
}
