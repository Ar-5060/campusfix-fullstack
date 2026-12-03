package com.campusfix.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campusFixOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CampusFix API")
                .version("v1")
                .description("University complaint and service management system. "
                        + "Acting user is sent in the X-User-Id header (demo identity, see docs).")
                .contact(new Contact().name("Anis").url("https://github.com/Ar-5060/campusfix-fullstack")));
    }
}
