package com.techretail.techretail_pedido.integracion;

import java.math.BigDecimal;

/**
 * Puerto de emision de comprobantes electronicos contra {@code techretail-facturacion-sunat} (D9).
 */
public interface FacturacionSoapClient {

    ResultadoFactura emitirFactura(Long idPedido, String ruc, BigDecimal monto, String descripcion);

    record ResultadoFactura(String numeroFactura, String estado, String fechaEmision) {
    }
}
