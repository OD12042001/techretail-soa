package com.techretail.techretail_pago.pago;

import com.techretail.techretail_pago.eventos.AmqpEventosConfig;
import com.techretail.techretail_pago.eventos.EventoEnvelope;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publicador RabbitMQ de {@code pago.aprobado} (S27, S36).
 *
 * <p>Publica el sobre comun en el exchange {@code techretail.eventos} con la
 * routing key {@code pago.aprobado}. El mensaje se marca persistente. Nunca
 * incluye datos de la tarjeta: solo id, pedido, monto, referencia e
 * identificador de cliente.</p>
 */
@Component
public class RabbitPagoAprobadoPublisher implements PagoAprobadoPublisher {

    public static final String ROUTING_KEY = "pago.aprobado";

    private final RabbitTemplate rabbitTemplate;

    public RabbitPagoAprobadoPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publicar(EventoPagoAprobado evento) {
        EventoEnvelope sobre = EventoEnvelope.de(ROUTING_KEY, evento);
        rabbitTemplate.convertAndSend(AmqpEventosConfig.EXCHANGE, ROUTING_KEY, sobre, mensaje -> {
            mensaje.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            return mensaje;
        });
    }
}
