package com.magicbaits.web;

import java.util.Map;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"com.magicbaits"})
public class OnlineStore {

	public static void main(String[] args) {
		SpringApplication application = new SpringApplication(OnlineStore.class);
		// Location relativa, para que funcione detras de un proxy con prefijo
		application.setDefaultProperties(Map.of("server.tomcat.use-relative-redirects", "true"));
		application.run(args);
	}
}
