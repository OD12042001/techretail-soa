package com.techretail.techretail_pedido.pedido;

import java.math.BigDecimal;

/**
 * Punto de extension para publicar {@code pedido.confirmado} (D8, S37).
 *
 * <p>La saga de P5 invocara esta interfaz cuando el pedido quede confirmado.
 * En P4 solo se deja el contrato y la implementacion RabbitMQ, sin llamador de
 * negocio.</p>
 */
public interface PedidoConfirmadoPublisher {

    void publicar(EventoPedidoConfirmado evento);

    /** Datos minimos del evento; el total ya incluye IGV (D4). */
    record EventoPedidoConfirmado(Long idPedido, Long idCliente, BigDecimal total, String estado) {
    }
}
