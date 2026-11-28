package com.techretail.techretail_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TechretailGatewayApplication {

	public static void main(String[] args) {
		SpringApplication.run(TechretailGatewayApplication.class, args);
	}

}
