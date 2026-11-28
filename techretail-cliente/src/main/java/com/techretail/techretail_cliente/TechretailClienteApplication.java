package com.techretail.techretail_cliente;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TechretailClienteApplication {

	public static void main(String[] args) {
		SpringApplication.run(TechretailClienteApplication.class, args);
	}

}
