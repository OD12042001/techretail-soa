package com.techretail.techretail_notificacion.eventos;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJacksonJavaTypeMapper;
import org.springframework.amqp.support.converter.JacksonJavaTypeMapper.TypePrecedence;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia declarativa de mensajeria (D8, S33, S34).
 *
 * <p>Exchange topic durable {@code techretail.eventos}; cola de notificaciones
 * de negocio ({@code pedido.confirmado}, {@code pago.aprobado}) y cola de
 * alertas ({@code stock.bajo}). Ambas colas dead-letter a
 * {@code techretail.eventos.dlx}, que enruta a la DLQ durable
 * {@code techretail.dlq}.</p>
 */
@Configuration
public class AmqpNotificacionConfig {

    public static final String EXCHANGE = "techretail.eventos";
    public static final String COLA_NOTIFICACIONES = "techretail.notificaciones";
    public static final String COLA_ALERTAS = "techretail.alertas";
    public static final String DLX = "techretail.eventos.dlx";
    public static final String COLA_DLQ = "techretail.dlq";
    public static final String RK_DLQ = "techretail.dlq";

    public static final String RK_PEDIDO_CONFIRMADO = "pedido.confirmado";
    public static final String RK_PAGO_APROBADO = "pago.aprobado";
    public static final String RK_STOCK_BAJO = "stock.bajo";

    @Bean
    TopicExchange eventosExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    DirectExchange eventosDlx() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    Queue colaNotificaciones() {
        return QueueBuilder.durable(COLA_NOTIFICACIONES)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(RK_DLQ)
                .build();
    }

    @Bean
    Queue colaAlertas() {
        return QueueBuilder.durable(COLA_ALERTAS)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(RK_DLQ)
                .build();
    }

    @Bean
    Queue colaDlq() {
        return QueueBuilder.durable(COLA_DLQ).build();
    }

    @Bean
    Binding bindingPedidoConfirmado(
            @Qualifier("colaNotificaciones") Queue colaNotificaciones,
            @Qualifier("eventosExchange") TopicExchange eventosExchange) {
        return BindingBuilder.bind(colaNotificaciones).to(eventosExchange).with(RK_PEDIDO_CONFIRMADO);
    }

    @Bean
    Binding bindingPagoAprobado(
            @Qualifier("colaNotificaciones") Queue colaNotificaciones,
            @Qualifier("eventosExchange") TopicExchange eventosExchange) {
        return BindingBuilder.bind(colaNotificaciones).to(eventosExchange).with(RK_PAGO_APROBADO);
    }

    @Bean
    Binding bindingStockBajo(
            @Qualifier("colaAlertas") Queue colaAlertas,
            @Qualifier("eventosExchange") TopicExchange eventosExchange) {
        return BindingBuilder.bind(colaAlertas).to(eventosExchange).with(RK_STOCK_BAJO);
    }

    @Bean
    Binding bindingDlq(
            @Qualifier("colaDlq") Queue colaDlq,
            @Qualifier("eventosDlx") DirectExchange eventosDlx) {
        return BindingBuilder.bind(colaDlq).to(eventosDlx).with(RK_DLQ);
    }

    @Bean
    JacksonJsonMessageConverter jsonMessageConverter() {
        DefaultJacksonJavaTypeMapper typeMapper = new DefaultJacksonJavaTypeMapper();
        typeMapper.setTypePrecedence(TypePrecedence.INFERRED);
        JacksonJsonMessageConverter converter = new JacksonJsonMessageConverter();
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
