package com.techretail.techretail_inventario.inventario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.techretail.techretail_inventario.eventos.AmqpEventosConfig;
import com.techretail.techretail_inventario.eventos.EventoEnvelope;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Verifica el contrato de publicacion de {@code stock.bajo} (S35, S41). */
@ExtendWith(MockitoExtension.class)
class RabbitStockBajoPublisherTests {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void publicaEnElExchangeConLaRoutingKeyYElSobreEsperado() {
        RabbitStockBajoPublisher publisher = new RabbitStockBajoPublisher(rabbitTemplate);
        StockBajoPublisher.EventoStockBajo evento = new StockBajoPublisher.EventoStockBajo(10L, 1L, 3, 5);

        publisher.publicar(evento);

        ArgumentCaptor<Object> sobre = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<MessagePostProcessor> postProcessor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(
                eq(AmqpEventosConfig.EXCHANGE),
                eq("stock.bajo"),
                sobre.capture(),
                postProcessor.capture());

        EventoEnvelope envelope = (EventoEnvelope) sobre.getValue();
        assertThat(envelope.eventId()).isNotBlank();
        assertThat(envelope.tipo()).isEqualTo("stock.bajo");
        assertThat(envelope.version()).isEqualTo(1);
        assertThat(envelope.timestamp()).isNotBlank();
        assertThat(envelope.payload()).isEqualTo(evento);

        Message message = postProcessor.getValue()
                .postProcessMessage(new Message(new byte[0], new MessageProperties()));
        assertThat(message.getMessageProperties().getDeliveryMode()).isEqualTo(MessageDeliveryMode.PERSISTENT);
    }

    @Test
    void elSobreSeSerializaComoJsonConLosCincoCampos() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setJavaTypeMapper(new DefaultJacksonJavaTypeMapper());
        EventoEnvelope envelope = EventoEnvelope.de(
                "stock.bajo", new StockBajoPublisher.EventoStockBajo(10L, 1L, 3, 5));

        Message message = converter.toMessage(envelope, new MessageProperties());

        assertThat(message.getMessageProperties().getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        JsonNode json = JsonMapper.builder().build().readTree(message.getBody());
        assertThat(json.size()).isEqualTo(5);
        assertThat(json.get("eventId").asString()).isNotBlank();
        assertThat(json.get("tipo").asString()).isEqualTo("stock.bajo");
        assertThat(json.get("version").asInt()).isEqualTo(1);
        assertThat(json.get("timestamp").asString()).isNotBlank();
        assertThat(json.get("payload").get("idProducto").asLong()).isEqualTo(10L);
    }
}
