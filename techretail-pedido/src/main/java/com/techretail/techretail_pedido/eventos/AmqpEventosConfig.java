package com.techretail.techretail_pedido.eventos;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracion AMQP de pedido (D8, S33).
 *
 * <p>Declara el exchange durable de eventos y el converter JSON explicito de
 * Jackson 3. La saga de P5 usara este backbone para publicar
 * {@code pedido.confirmado} y reaccionar a los eventos de pago, inventario y
 * facturacion.</p>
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
