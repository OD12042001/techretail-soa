package com.techretail.techretail_inventario.eventos;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion AMQP de inventario (D8, S33).
 *
 * <p>Declara el exchange durable de eventos y el converter JSON explicito de
 * Jackson 3. Se usa {@link DefaultJacksonJavaTypeMapper} con
 * {@code TypePrecedence.INFERRED}: cada servicio tiene sus propias clases y el
 * consumidor usa el tipo inferido de la firma del listener, sin acoplarse al
 * nombre de clase del productor.</p>
 */
@Configuration
public class AmqpEventosConfig {

    public static final String EXCHANGE = "techretail.eventos";

    @Bean
    TopicExchange eventosExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    JacksonJsonMessageConverter jsonMessageConverter() {
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setJavaTypeMapper(new DefaultJacksonJavaTypeMapper());
        return converter;
    }
}
