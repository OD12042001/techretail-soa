package com.techretail.techretail_producto;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TechretailProductoApplication {

	public static void main(String[] args) {
		SpringApplication.run(TechretailProductoApplication.class, args);
	}

}
