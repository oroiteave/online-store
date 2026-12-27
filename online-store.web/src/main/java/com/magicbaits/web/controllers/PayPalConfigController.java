package com.magicbaits.web.controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** El navegador usa el mismo client-id que el servidor (es publico; el secret nunca sale). */
@RestController
public class PayPalConfigController {

	private final Map<String, String> config;

	public PayPalConfigController(@Value("${paypal.client-id:}") String clientId,
			@Value("${paypal.currency:USD}") String currency) {
		this.config = Map.of("clientId", clientId, "currency", currency);
	}

	@GetMapping("/paypal/config")
	public Map<String, String> config() {
		return config;
	}
}
