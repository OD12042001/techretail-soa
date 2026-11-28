package com.techretail.techretail_notificacion.eventos;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper.TypePrecedence;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

/** Topologia declarativa: exchange, colas, DLX/DLQ y bindings (S33, S34). */
class AmqpNotificacionConfigTests {

    private final AmqpNotificacionConfig config = new AmqpNotificacionConfig();

    @Test
    void declaraElExchangeTopicDurableDeEventos() {
        TopicExchange exchange = config.eventosExchange();

        assertThat(exchange.getName()).isEqualTo("techretail.eventos");
        assertThat(exchange.getType()).isEqualTo("topic");
        assertThat(exchange.isDurable()).isTrue();
        assertThat(exchange.isAutoDelete()).isFalse();
    }

    @Test
    void lasColasDeNegocioYAlertasDeadLetteredApuntanAlDlx() {
        Queue notificaciones = config.colaNotificaciones();
        assertThat(notificaciones.getName()).isEqualTo("techretail.notificaciones");
        assertThat(notificaciones.isDurable()).isTrue();
        assertThat(notificaciones.getArguments())
                .containsEntry("x-dead-letter-exchange", "techretail.eventos.dlx")
                .containsEntry("x-dead-letter-routing-key", "techretail.dlq");

        Queue alertas = config.colaAlertas();
        assertThat(alertas.getName()).isEqualTo("techretail.alertas");
        assertThat(alertas.isDurable()).isTrue();
        assertThat(alertas.getArguments())
                .containsEntry("x-dead-letter-exchange", "techretail.eventos.dlx")
                .containsEntry("x-dead-letter-routing-key", "techretail.dlq");
    }

    @Test
    void laDlqEsDurableYNoReencola() {
        Queue dlq = config.colaDlq();

        assertThat(dlq.getName()).isEqualTo("techretail.dlq");
        assertThat(dlq.isDurable()).isTrue();
        assertThat(dlq.getArguments()).isEmpty();

        DirectExchange dlx = config.eventosDlx();
        assertThat(dlx.getName()).isEqualTo("techretail.eventos.dlx");
        assertThat(dlx.getType()).isEqualTo("direct");
        assertThat(dlx.isDurable()).isTrue();

        Binding binding = config.bindingDlq(dlq, dlx);
        assertThat(binding.getExchange()).isEqualTo("techretail.eventos.dlx");
        assertThat(binding.getDestination()).isEqualTo("techretail.dlq");
        assertThat(binding.getRoutingKey()).isEqualTo("techretail.dlq");
    }

    @Test
    void losBindingsEnrutanLasTresRoutingKeysDelContrato() {
        Queue notificaciones = config.colaNotificaciones();
        Queue alertas = config.colaAlertas();
        TopicExchange exchange = config.eventosExchange();

        Binding pedido = config.bindingPedidoConfirmado(notificaciones, exchange);
        assertThat(pedido.getExchange()).isEqualTo("techretail.eventos");
        assertThat(pedido.getDestination()).isEqualTo("techretail.notificaciones");
        assertThat(pedido.getRoutingKey()).isEqualTo("pedido.confirmado");

        Binding pago = config.bindingPagoAprobado(notificaciones, exchange);
        assertThat(pago.getDestination()).isEqualTo("techretail.notificaciones");
        assertThat(pago.getRoutingKey()).isEqualTo("pago.aprobado");

        Binding stock = config.bindingStockBajo(alertas, exchange);
        assertThat(stock.getDestination()).isEqualTo("techretail.alertas");
        assertThat(stock.getRoutingKey()).isEqualTo("stock.bajo");
    }

    @Test
    @SuppressWarnings("unchecked")
    void elConverterJsonUsaPrecedenciaInferidaYDeserializaTypeIdExterno() {
        JacksonJsonMessageConverter converter = config.jsonMessageConverter();
        assertThat(converter.getJavaTypeMapper())
                .isInstanceOfSatisfying(DefaultJacksonJavaTypeMapper.class,
                        mapper -> assertThat(mapper.getTypePrecedence()).isEqualTo(TypePrecedence.INFERRED));

        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setContentEncoding(StandardCharsets.UTF_8.name());
        props.setHeader("__TypeId__", "com.techretail.techretail_pago.eventos.EventoEnvelope");
        props.setInferredArgumentType(EventoEnvelope.class);

        String json = """
                {
                  "eventId": "evt-001",
                  "tipo": "pago.aprobado",
                  "version": 1,
                  "timestamp": "2026-11-23T22:00:00-05:00",
                  "payload": { "idPago": 501, "idPedido": 1001, "monto": 7000.00 }
                }
                """;
        Message message = new Message(json.getBytes(StandardCharsets.UTF_8), props);

        Object resultado = converter.fromMessage(message);
        assertThat(resultado).isInstanceOf(EventoEnvelope.class);
        EventoEnvelope sobre = (EventoEnvelope) resultado;
        assertThat(sobre.eventId()).isEqualTo("evt-001");
        assertThat(sobre.tipo()).isEqualTo("pago.aprobado");
        assertThat(sobre.version()).isEqualTo(1);
        assertThat((Map<String, Object>) sobre.payload()).containsEntry("idPago", 501);
    }
}
