package com.magicbaits.core.payments;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** API Orders v2 de PayPal: comprueba monto y moneda antes de cobrar. */
@Component
public class PayPalPaymentGateway implements PaymentGateway {

	private static final Logger LOG = LoggerFactory.getLogger(PayPalPaymentGateway.class);
	private static final Duration TIMEOUT = Duration.ofSeconds(15);

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
	private final ObjectMapper json = new ObjectMapper();
	private final String baseUrl;
	private final String clientId;
	private final String clientSecret;
	private final String currency;
	private final boolean verify;

	public PayPalPaymentGateway(@Value("${paypal.base-url:https://api-m.sandbox.paypal.com}") String baseUrl,
			@Value("${paypal.client-id:}") String clientId,
			@Value("${paypal.client-secret:}") String clientSecret,
			@Value("${paypal.currency:USD}") String currency,
			@Value("${paypal.verify:true}") boolean verify) {
		this.baseUrl = baseUrl;
		this.clientId = clientId;
		this.clientSecret = clientSecret;
		this.currency = currency;
		this.verify = verify;
	}

	@Override
	public void capture(String orderId, BigDecimal expectedAmount) {
		if (!verify) {
			LOG.warn("paypal.verify=false: se acepta la compra SIN cobrar. Usar solo en desarrollo.");
			return;
		}
		if (clientId.isBlank() || clientSecret.isBlank()) {
			throw new PaymentException("Faltan paypal.client-id y paypal.client-secret");
		}
		if (orderId == null || !orderId.matches("[A-Za-z0-9-]{1,64}")) {
			throw new PaymentException("Orden de pago ausente o invalida");
		}
		String token = accessToken();
		String orderUrl = "/v2/checkout/orders/" + orderId;

		JsonNode order = send(authorized(orderUrl, token).GET());
		JsonNode units = order.path("purchase_units");
		JsonNode amount = units.path(0).path("amount");
		if (!"APPROVED".equals(order.path("status").asText()) || units.size() != 1
				|| !currency.equals(amount.path("currency_code").asText())
				|| new BigDecimal(amount.path("value").asText("0")).compareTo(expectedAmount) != 0) {
			throw new PaymentException("La orden " + orderId + " no esta aprobada o no coincide con el precio");
		}

		JsonNode result;
		try {
			result = send(authorized(orderUrl + "/capture", token)
					.header("Content-Type", "application/json")
					.header("PayPal-Request-Id", "capture-" + orderId)
					.POST(HttpRequest.BodyPublishers.ofString("{}")));
		} catch (PaymentException e) {
			// La respuesta se pudo perder despues de cobrar: se consulta el estado real
			result = send(authorized(orderUrl, token).GET());
		}
		JsonNode capture = result.path("purchase_units").path(0).path("payments").path("captures").path(0);
		if (!"COMPLETED".equals(result.path("status").asText())
				|| !"COMPLETED".equals(capture.path("status").asText())) {
			throw new PaymentException("PayPal no completo el cobro de la orden " + orderId);
		}
		LOG.info("Cobro completado: orden {} captura {}", orderId, capture.path("id").asText());
	}

	private String accessToken() {
		String basic = Base64.getEncoder()
				.encodeToString((clientId + ":" + clientSecret).getBytes(StandardCharsets.UTF_8));
		JsonNode response = send(request("/v1/oauth2/token")
				.header("Authorization", "Basic " + basic)
				.header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials")));
		return response.path("access_token").asText();
	}

	private HttpRequest.Builder request(String path) {
		return HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(TIMEOUT);
	}

	private HttpRequest.Builder authorized(String path, String token) {
		return request(path).header("Authorization", "Bearer " + token);
	}

	private JsonNode send(HttpRequest.Builder builder) {
		try {
			HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() / 100 != 2) {
				throw new PaymentException("PayPal respondio " + response.statusCode());
			}
			return json.readTree(response.body());
		} catch (IOException e) {
			throw new PaymentException("No se pudo contactar a PayPal", e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new PaymentException("Pago interrumpido", e);
		}
	}
}
