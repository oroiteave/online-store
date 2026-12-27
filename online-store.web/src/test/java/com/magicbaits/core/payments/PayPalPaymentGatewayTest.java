package com.magicbaits.core.payments;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class PayPalPaymentGatewayTest {

	private HttpServer paypal;
	private String status = "APPROVED";
	private String captureStatus = "COMPLETED";
	private int captures;

	@BeforeEach
	void start() throws IOException {
		paypal = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		paypal.createContext("/", exchange -> {
			String path = exchange.getRequestURI().getPath();
			String body;
			if (path.endsWith("/token")) {
				body = "{\"access_token\":\"t\"}";
			} else if (path.endsWith("/capture")) {
				captures++;
				body = "{\"status\":\"COMPLETED\",\"purchase_units\":[{\"payments\":{\"captures\":[{\"status\":\""
						+ captureStatus + "\"}]}}]}";
			} else {
				body = "{\"status\":\"" + status
						+ "\",\"purchase_units\":[{\"amount\":{\"currency_code\":\"USD\",\"value\":\"400.00\"}}]}";
			}
			byte[] bytes = body.getBytes();
			exchange.sendResponseHeaders(200, bytes.length);
			exchange.getResponseBody().write(bytes);
			exchange.close();
		});
		paypal.start();
	}

	@AfterEach
	void stop() {
		paypal.stop(0);
	}

	private PayPalPaymentGateway gateway(String secret) {
		String url = "http://127.0.0.1:" + paypal.getAddress().getPort();
		return new PayPalPaymentGateway(url, "id", secret, "USD", true);
	}

	@Test
	void capturesAnApprovedOrderWithTheRightAmount() {
		gateway("secret").capture("ORDER1", new BigDecimal("400.0"));
		assertEquals(1, captures);
	}

	@Test
	void rejectsADifferentAmountWithoutCharging() {
		assertThrows(PaymentException.class, () -> gateway("secret").capture("ORDER1", new BigDecimal("1500")));
		assertEquals(0, captures);
	}

	@Test
	void rejectsAnOrderAlreadyUsed() {
		status = "COMPLETED";
		assertThrows(PaymentException.class, () -> gateway("secret").capture("ORDER1", new BigDecimal("400")));
		assertEquals(0, captures);
	}

	@Test
	void rejectsAPendingCapture() {
		captureStatus = "PENDING";
		assertThrows(PaymentException.class, () -> gateway("secret").capture("ORDER1", new BigDecimal("400")));
	}

	@Test
	void failsClosedWithoutCredentialsOrOrder() {
		assertThrows(PaymentException.class, () -> gateway("").capture("ORDER1", BigDecimal.ONE));
		assertThrows(PaymentException.class, () -> gateway("secret").capture(null, BigDecimal.ONE));
	}
}
