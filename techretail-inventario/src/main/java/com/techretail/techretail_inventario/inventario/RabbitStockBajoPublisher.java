package com.techretail.techretail_inventario.inventario;

import com.techretail.techretail_inventario.eventos.AmqpEventosConfig;
import com.techretail.techretail_inventario.eventos.EventoEnvelope;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publicador RabbitMQ de {@code stock.bajo} (S19, S35).
 *
 * <p>Publica el sobre comun en el exchange {@code techretail.eventos} con la
 * routing key {@code stock.bajo}. El mensaje se marca persistente para
 * sobrevivir a un reinicio del broker.</p>
 */
@Component
public class RabbitStockBajoPublisher implements StockBajoPublisher {

    public static final String ROUTING_KEY = "stock.bajo";

    private final RabbitTemplate rabbitTemplate;

    public RabbitStockBajoPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publicar(EventoStockBajo evento) {
        EventoEnvelope sobre = EventoEnvelope.de(ROUTING_KEY, evento);
        rabbitTemplate.convertAndSend(AmqpEventosConfig.EXCHANGE, ROUTING_KEY, sobre, mensaje -> {
            mensaje.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            return mensaje;
        });
    }
}
