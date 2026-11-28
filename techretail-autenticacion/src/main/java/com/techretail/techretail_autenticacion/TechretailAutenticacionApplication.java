package com.techretail.techretail_autenticacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class TechretailAutenticacionApplication {

	public static void main(String[] args) {
		SpringApplication.run(TechretailAutenticacionApplication.class, args);
	}

}
