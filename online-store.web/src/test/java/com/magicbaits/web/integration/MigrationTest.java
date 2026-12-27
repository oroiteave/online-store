package com.magicbaits.web.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** La migracion de una base antigua con filas huerfanas no debe fallar ni perder datos. */
@Testcontainers(disabledWithoutDocker = true)
class MigrationTest {

	@Container
	static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0");

	@Test
	void migratesLegacyDataKeepingOrphanRowsAside() {
		Flyway.configure().dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword()).target("1").load()
				.migrate();
		JdbcTemplate jdbc = new JdbcTemplate(
				new DriverManagerDataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword()));
		jdbc.update("INSERT INTO product (id, product_name, price, category_id) VALUES (1, 'A', 10, 99)");
		jdbc.update("INSERT INTO purchase (id, fk_purchase_user, shipping_company, status) VALUES (1, 77, 'x', 'CONFIRMADO')");
		jdbc.update("INSERT INTO purchase_product VALUES (1, 1), (1, 500), (600, 1)");

		Flyway.configure().dataSource(MYSQL.getJdbcUrl(), MYSQL.getUsername(), MYSQL.getPassword()).load().migrate();

		assertEquals(1, count(jdbc, "purchase_product"));
		assertEquals(2, count(jdbc, "purchase_product_huerfano"));
		assertEquals(1, count(jdbc, "product WHERE category_id IS NULL AND active"));
		assertEquals(1, count(jdbc, "purchase WHERE fk_purchase_user IS NULL"));
	}

	private int count(JdbcTemplate jdbc, String from) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + from, Integer.class);
	}
}
