package com.techretail.techretail_pedido.integracion;

import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableFeignClients(basePackages = "com.techretail.techretail_pedido.integracion")
public class FeignIntegracionConfig {
}
