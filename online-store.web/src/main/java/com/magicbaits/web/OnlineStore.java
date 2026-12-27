package com.magicbaits.web;

import java.util.Map;

import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// sin usuario generado por Spring Security: el login es propio
@SpringBootApplication(scanBasePackages = {"com.magicbaits"}, exclude = UserDetailsServiceAutoConfiguration.class)
public class OnlineStore {

	public static void main(String[] args) {
		SpringApplication application = new SpringApplication(OnlineStore.class);
		// Location relativa, para que funcione detras de un proxy con prefijo
		application.setDefaultProperties(Map.of("server.tomcat.use-relative-redirects", "true"));
		application.run(args);
	}

}