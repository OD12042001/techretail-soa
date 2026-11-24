package com.techretail.techretail_pago.pago;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.techretail.techretail_pago.eventos.AmqpEventosConfig;
import com.techretail.techretail_pago.eventos.EventoEnvelope;
import java.math.BigDecimal;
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

/** Verifica el contrato de publicacion de {@code pago.aprobado} (S36, S41). */
@ExtendWith(MockitoExtension.class)
class RabbitPagoAprobadoPublisherTests {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void publicaEnElExchangeConLaRoutingKeyYElSobreEsperado() {
        RabbitPagoAprobadoPublisher publisher = new RabbitPagoAprobadoPublisher(rabbitTemplate);
        PagoAprobadoPublisher.EventoPagoAprobado evento = new PagoAprobadoPublisher.EventoPagoAprobado(
                501L, 1001L, new BigDecimal("7000.00"), "PAGO-501", 42L);

        publisher.publicar(evento);

        ArgumentCaptor<Object> sobre = ArgumentCaptor.forClass(Object.class);
        ArgumentCaptor<MessagePostProcessor> postProcessor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(rabbitTemplate).convertAndSend(
                eq(AmqpEventosConfig.EXCHANGE),
                eq("pago.aprobado"),
                sobre.capture(),
                postProcessor.capture());

        EventoEnvelope envelope = (EventoEnvelope) sobre.getValue();
        assertThat(envelope.eventId()).isNotBlank();
        assertThat(envelope.tipo()).isEqualTo("pago.aprobado");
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
                "pago.aprobado",
                new PagoAprobadoPublisher.EventoPagoAprobado(
                        501L, 1001L, new BigDecimal("7000.00"), "PAGO-501", 42L));

        Message message = converter.toMessage(envelope, new MessageProperties());

        assertThat(message.getMessageProperties().getContentType()).isEqualTo(MessageProperties.CONTENT_TYPE_JSON);
        JsonNode json = JsonMapper.builder().build().readTree(message.getBody());
        assertThat(json.size()).isEqualTo(5);
        assertThat(json.get("eventId").asString()).isNotBlank();
        assertThat(json.get("tipo").asString()).isEqualTo("pago.aprobado");
        assertThat(json.get("version").asInt()).isEqualTo(1);
        assertThat(json.get("timestamp").asString()).isNotBlank();
        assertThat(json.get("payload").get("referencia").asString()).isEqualTo("PAGO-501");
        assertThat(json.get("payload").get("idCliente").asLong()).isEqualTo(42L);
    }
}
