package com.techretail.techretail_pedido.integracion;

import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;

/**
 * Configuracion por cliente Feign para rutas publicas (Producto).
 */
public class PublicServiceFeignConfig {

    @Bean
    public ErrorDecoder publicFeignErrorDecoder() {
        return new FeignErrorDecoder();
    }
}
