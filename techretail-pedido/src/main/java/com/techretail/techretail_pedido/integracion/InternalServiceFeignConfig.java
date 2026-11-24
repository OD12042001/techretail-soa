package com.techretail.techretail_pedido.integracion;

import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

/**
 * Configuracion por cliente Feign para rutas {@code /internal/**} (D3).
 *
 * <p>No lleva {@code @Configuration} a proposito para que el interceptor
 * {@code X-Service-Key} aplique solo a los clientes internos y no a rutas
 * publicas.</p>
 */
public class InternalServiceFeignConfig {

    public static final String CABECERA_SERVICE_KEY = "X-Service-Key";

    @Bean
    public RequestInterceptor serviceKeyRequestInterceptor(
            @Value("${techretail.internal.service-key}") String serviceKey) {
        return template -> template.header(CABECERA_SERVICE_KEY, serviceKey);
    }

    @Bean
    public ErrorDecoder internalFeignErrorDecoder() {
        return new FeignErrorDecoder();
    }
}
