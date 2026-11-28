package com.techretail.techretail_pedido.pedido;

import com.techretail.techretail_pedido.eventos.AmqpEventosConfig;
import com.techretail.techretail_pedido.eventos.EventoEnvelope;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publicador RabbitMQ de {@code pedido.confirmado} (S37).
 *
 * <p>Publica el sobre comun en el exchange {@code techretail.eventos} con la
 * routing key {@code pedido.confirmado}. El mensaje se marca persistente.
 * Queda listo para que la saga de P5 lo invoque.</p>
 */
@Component
public class RabbitPedidoConfirmadoPublisher implements PedidoConfirmadoPublisher {

    public static final String ROUTING_KEY = "pedido.confirmado";

    private final RabbitTemplate rabbitTemplate;

    public RabbitPedidoConfirmadoPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publicar(EventoPedidoConfirmado evento) {
        EventoEnvelope sobre = EventoEnvelope.de(ROUTING_KEY, evento);
        rabbitTemplate.convertAndSend(AmqpEventosConfig.EXCHANGE, ROUTING_KEY, sobre, mensaje -> {
            mensaje.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            return mensaje;
        });
    }
}
