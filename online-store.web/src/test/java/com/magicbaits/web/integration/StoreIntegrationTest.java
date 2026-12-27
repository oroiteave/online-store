package com.magicbaits.web.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.magicbaits.core.payments.PaymentException;
import com.magicbaits.core.payments.PaymentGateway;
import com.magicbaits.web.OnlineStore;
import com.magicbaits.web.security.AppUserDetails;

@SpringBootTest(classes = OnlineStore.class)
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class StoreIntegrationTest {

	@Container
	@ServiceConnection
	static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0");

	@DynamicPropertySource
	static void images(DynamicPropertyRegistry registry) throws Exception {
		Path folder = Files.createTempDirectory("images");
		registry.add("app.images.dir", folder::toString);
	}

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@MockBean
	PaymentGateway payments;

	private static final String PASSWORD = "secreta.123";

	@BeforeEach
	void clean() {
		for (String table : new String[] { "purchase_product", "purchase", "inventory", "product", "address" }) {
			jdbc.update("DELETE FROM " + table);
		}
		jdbc.update("UPDATE user SET referrer_user_id = NULL");
		jdbc.update("DELETE FROM user");
	}

	private int register(String email, jakarta.servlet.http.Cookie... cookies) throws Exception {
		var request = post("/user").with(csrf()).param("firstName", "Ana").param("lastName", "Perez")
				.param("email", email).param("password", PASSWORD).param("confirmPassword", PASSWORD);
		if (cookies.length > 0) {
			request.cookie(cookies);
		}
		mvc.perform(request).andExpect(redirectedUrl("sign-in.html"));
		return jdbc.queryForObject("SELECT id FROM user WHERE email = ?", Integer.class, email);
	}

	private static org.springframework.test.web.servlet.request.RequestPostProcessor as(int id, String role) {
		return user(new AppUserDetails(id, "x@example.com", "", role));
	}

	private int product(int stock) {
		jdbc.update("INSERT INTO product (product_name, price, category_id, image_name, description) "
				+ "VALUES ('Portatil', 400.00, 1, 'a.png', 'd')");
		int id = jdbc.queryForObject("SELECT MAX(id) FROM product", Integer.class);
		jdbc.update("INSERT INTO inventory (product_id, stock) VALUES (?, ?)", id, stock);
		return id;
	}

	private MockHttpServletRequestBuilder buy(int userId, int productId, String order) {
		return post("/purchase").with(csrf()).with(as(userId, "ROLE_CUSTOMER")).param("productId", "" + productId)
				.param("flexRadioDefault", "localPickup").param("orderId", order);
	}

	private int stock(int productId) {
		return jdbc.queryForObject("SELECT stock FROM inventory WHERE product_id = ?", Integer.class, productId);
	}

	private int count(String table) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
	}

	@Test
	void anonymousAndCustomersCannotUseAdminEndpoints() throws Exception {
		mvc.perform(get("/purchase")).andExpect(status().isUnauthorized());
		mvc.perform(delete("/product/delete?id=1").with(csrf())).andExpect(status().isUnauthorized());
		mvc.perform(get("/user?id=1").with(as(1, "ROLE_CUSTOMER"))).andExpect(status().isForbidden());
		mvc.perform(get("/admin/panel.html")).andExpect(redirectedUrl("../sign-in.html"));
		mvc.perform(get("/checkout.html")).andExpect(redirectedUrl("sign-in.html"));
		mvc.perform(get("/category")).andExpect(status().isOk());
	}

	@Test
	void writesNeedACsrfToken() throws Exception {
		mvc.perform(put("/user").with(as(1, "ROLE_CUSTOMER")).param("firstName", "a").param("lastName", "b"))
				.andExpect(status().isForbidden());
	}

	@Test
	void loginBlocksAfterFiveWrongPasswords() throws Exception {
		register("bloqueo@example.com");
		var login = formLogin("/session/login").userParameter("email").user("bloqueo@example.com");
		mvc.perform(login.password(PASSWORD)).andExpect(redirectedUrl("../index.html"));
		for (int i = 0; i < 5; i++) {
			mvc.perform(login.password("mala")).andExpect(redirectedUrl("../sign-in.html"));
		}
		mvc.perform(login.password(PASSWORD)).andExpect(redirectedUrl("../sign-in.html"));
	}

	@Test
	void profileUpdateKeepsTheReferrerAndHidesThePassword() throws Exception {
		int referrer = register("uno@example.com");
		String code = jdbc.queryForObject("SELECT partner_code FROM user WHERE id = ?", String.class, referrer);
		int referred = register("dos@example.com", new jakarta.servlet.http.Cookie("partner_code", code));

		mvc.perform(put("/user").with(csrf()).with(as(referred, "ROLE_CUSTOMER")).param("firstName", "Eva")
				.param("lastName", "Sol")).andExpect(status().isOk());

		assertEquals(referrer,
				jdbc.queryForObject("SELECT referrer_user_id FROM user WHERE id = ?", Integer.class, referred));
		mvc.perform(get("/user/current").with(as(referred, "ROLE_CUSTOMER")))
				.andExpect(jsonPath("$.firstName").value("Eva")).andExpect(jsonPath("$.password").doesNotExist());
	}

	@Test
	void purchaseSavesThePaymentOrderAndCannotReuseIt() throws Exception {
		int buyer = register("compra@example.com");
		int id = product(5);

		mvc.perform(buy(buyer, id, "ORDER1")).andExpect(redirectedUrl("transaction-approve.html"));
		mvc.perform(buy(buyer, id, "ORDER1")).andExpect(redirectedUrl("transaction-fail.html"));

		assertEquals(4, stock(id));
		assertEquals("ORDER1", jdbc.queryForObject("SELECT payment_order_id FROM purchase", String.class));
		mvc.perform(get("/purchase/pages?page=1").with(as(1, "ROLE_ADMIN")))
				.andExpect(jsonPath("$.userEmails[0]").value("compra@example.com"))
				.andExpect(jsonPath("$.purchases[0].products[0].productName").value("Portatil"));
	}

	@Test
	void failedPaymentRollsBackStockAndPurchase() throws Exception {
		int buyer = register("fallo@example.com");
		int id = product(2);
		doThrow(new PaymentException("rechazado")).when(payments).capture(anyString(), any());

		mvc.perform(buy(buyer, id, "ORDER2")).andExpect(redirectedUrl("transaction-fail.html"));

		assertEquals(2, stock(id));
		assertEquals(0, count("purchase"));
		assertEquals(0, count("purchase_product"));
	}

	@Test
	void deletingASoldProductOnlyHidesIt() throws Exception {
		int buyer = register("archivo@example.com");
		int sold = product(3);
		int unsold = product(3);
		mvc.perform(buy(buyer, sold, "ORDER3")).andExpect(redirectedUrl("transaction-approve.html"));

		for (int id : new int[] { sold, unsold }) {
			mvc.perform(delete("/product/delete?id=" + id).with(csrf()).with(as(1, "ROLE_ADMIN")))
					.andExpect(content().string("Producto eliminado con exito"));
			mvc.perform(get("/product?id=" + id)).andExpect(status().isNotFound());
		}

		assertEquals(1, count("product"));
		mvc.perform(get("/purchase/user?page=1").with(as(buyer, "ROLE_CUSTOMER")))
				.andExpect(jsonPath("$.purchases[0].products[0].productName").value("Portatil"));
		mvc.perform(buy(buyer, sold, "ORDER4")).andExpect(redirectedUrl("out-of-stock.html"));
	}

	@Test
	void invalidDataIsRejectedWithA400() throws Exception {
		mvc.perform(put("/product/update").with(csrf()).with(as(1, "ROLE_ADMIN")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"id\":1,\"productName\":\"\",\"price\":-1,\"description\":\"d\",\"categoryName\":\"TV\",\"stock\":1}"))
				.andExpect(status().isBadRequest());
		mvc.perform(multipart("/product/add").file(new MockMultipartFile("productImage", "x.png", "image/png",
				"no soy una imagen".getBytes())).param("productName", "p").param("price", "10").param("description", "d")
				.param("category", "1").param("productStock", "1").with(csrf()).with(as(1, "ROLE_ADMIN")))
				.andExpect(status().isBadRequest());
		assertEquals(0, count("product"));
	}
}
