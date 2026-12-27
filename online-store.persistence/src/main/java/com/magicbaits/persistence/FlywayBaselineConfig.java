package com.magicbaits.persistence;

import org.springframework.boot.autoconfigure.flyway.FlywayConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Una base creada antes de Flyway se toma como version 1 y solo recibe las migraciones posteriores. */
@Configuration
public class FlywayBaselineConfig {

	@Bean
	FlywayConfigurationCustomizer baselineExistingDatabase() {
		return flyway -> flyway.baselineOnMigrate(true).baselineVersion("1");
	}
}
