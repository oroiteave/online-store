package com.magicbaits.web.config;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.magicbaits.persistence.enteties.impl.DefaultUser;

import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableTransactionManagement
public class WebConfig implements WebMvcConfigurer{
	
	@Value("${app.images.dir:../product-images}")
	private String imagesDir;
	
	private interface HidePassword {
		@JsonIgnore
		String getPassword();
	}
	
	@Bean
	Jackson2ObjectMapperBuilderCustomizer hidePasswordInJson() {
		return builder -> builder.mixIn(DefaultUser.class, HidePassword.class);
	}
	
	@Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/product-images/**")
                .addResourceLocations(Path.of(imagesDir).toAbsolutePath().toUri() + "/");
    }

}
