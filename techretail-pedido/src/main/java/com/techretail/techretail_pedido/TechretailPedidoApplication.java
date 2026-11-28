package com.techretail.techretail_pedido;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TechretailPedidoApplication {

	public static void main(String[] args) {
		SpringApplication.run(TechretailPedidoApplication.class, args);
	}

}
