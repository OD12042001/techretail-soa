package com.techretail.techretail_pedido.pedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Representacion publica del pedido y sus referencias de correlacion en la saga.
 *
 * <p>Expone tanto {@code subtotal} como {@code baseImponible} con el mismo
 * importe sin IGV para mantener compatibilidad con el esquema V1 y el contrato
 * congelado.</p>
 */
public record PedidoResponse(
        Long id,
        Long idCliente,
        Long idTienda,
        String estado,
        String metodoPago,
        List<ItemPedidoResponse> items,
        BigDecimal subtotal,
        BigDecimal baseImponible,
        BigDecimal igv,
        BigDecimal total,
        Long idReserva,
        Long idPago,
        String referenciaPago,
        String ultimos4,
        String rucFacturacion,
        String numeroFactura,
        String motivoEstado,
        LocalDateTime fechaCreacion) {

    public record ItemPedidoResponse(
            Long idProducto,
            Long idTienda,
            String nombre,
            Integer cantidad,
            BigDecimal precioUnitario,
            BigDecimal subtotal) {
    }

    public static PedidoResponse desde(Pedido pedido) {
        List<ItemPedidoResponse> lineas = pedido.getItems().stream()
                .map(item -> new ItemPedidoResponse(
                        item.getIdProducto(),
                        item.getIdTienda(),
                        item.getNombreProducto(),
                        item.getCantidad(),
                        item.getPrecioUnitario(),
                        item.getSubtotal()))
                .toList();

        return new PedidoResponse(
                pedido.getId(),
                pedido.getIdCliente(),
                pedido.getIdTienda(),
                pedido.getEstado(),
                pedido.getMetodoPago(),
                lineas,
                pedido.getSubtotal(),
                pedido.getSubtotal(),
                pedido.getIgv(),
                pedido.getTotal(),
                pedido.getIdReserva(),
                pedido.getIdPago(),
                pedido.getReferenciaPago(),
                pedido.getUltimos4Tarjeta(),
                pedido.getRucFacturacion(),
                pedido.getNumeroFactura(),
                pedido.getMotivoEstado(),
                pedido.getFechaCreacion());
    }
}
