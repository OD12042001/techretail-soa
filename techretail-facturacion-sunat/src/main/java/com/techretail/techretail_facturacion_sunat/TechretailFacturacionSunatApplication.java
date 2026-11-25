package com.techretail.techretail_facturacion_sunat;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TechretailFacturacionSunatApplication {

	public static void main(String[] args) {
		SpringApplication.run(TechretailFacturacionSunatApplication.class, args);
	}

}
