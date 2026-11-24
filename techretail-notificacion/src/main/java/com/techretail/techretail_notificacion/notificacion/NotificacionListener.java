package com.techretail.techretail_notificacion.notificacion;

import com.techretail.techretail_notificacion.eventos.AmqpNotificacionConfig;
import com.techretail.techretail_notificacion.eventos.EventoEnvelope;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumidores de las colas de notificacion y alertas (S39).
 *
 * <p>Las pruebas invocan estos metodos directamente, sin broker. Un evento
 * duplicado se ignora; un payload invalido lanza {@link EventoInvalidoException}
 * y el contenedor lo envia a la DLQ tras agotar los reintentos.</p>
 */
@Component
public class NotificacionListener {

    private final NotificacionService notificacionService;

    public NotificacionListener(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @RabbitListener(queues = AmqpNotificacionConfig.COLA_NOTIFICACIONES)
    public void consumirNotificacion(EventoEnvelope evento) {
        notificacionService.registrar(evento);
    }

    @RabbitListener(queues = AmqpNotificacionConfig.COLA_ALERTAS)
    public void consumirAlerta(EventoEnvelope evento) {
        notificacionService.registrar(evento);
    }
}
