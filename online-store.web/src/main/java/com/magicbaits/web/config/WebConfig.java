package com.magicbaits.web.config;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.magicbaits.persistence.entities.impl.DefaultAddress;
import com.magicbaits.persistence.entities.impl.DefaultPurchase;
import com.magicbaits.persistence.entities.impl.DefaultUser;

@Configuration
public class WebConfig implements WebMvcConfigurer {

	@Value("${app.images.dir:../product-images}")
	private String imagesDir;

	/* Campos de las entidades que nunca deben salir en las respuestas JSON */

	private interface UserJson {
		@JsonIgnore
		String getPassword();

		@JsonIgnore
		Object getReferrerUser();
	}

	private interface AddressJson {
		@JsonIgnore
		Object getUser();
	}

	private interface PurchaseJson {
		@JsonIgnore
		String getCustomerEmail();

		@JsonIgnore
		String getPaymentOrderId();
	}

	@Bean
	Jackson2ObjectMapperBuilderCustomizer hidePrivateFields() {
		return builder -> builder.mixIn(DefaultUser.class, UserJson.class)
				.mixIn(DefaultAddress.class, AddressJson.class)
				.mixIn(DefaultPurchase.class, PurchaseJson.class);
	}

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry.addResourceHandler("/product-images/**")
				.addResourceLocations(Path.of(imagesDir).toAbsolutePath().toUri() + "/");
	}
}
