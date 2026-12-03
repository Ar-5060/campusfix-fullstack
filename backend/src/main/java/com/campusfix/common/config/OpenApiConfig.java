package com.campusfix.common.config;

import com.campusfix.common.security.ActingUser;
import com.campusfix.common.security.CurrentUserArgumentResolver;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.utils.SpringDocUtils;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

@Configuration
public class OpenApiConfig {

    static {
        // Hide the CurrentUser parameter itself; we document the header instead (below).
        SpringDocUtils.getConfig().addAnnotationsToIgnore(ActingUser.class);
    }

    @Bean
    public OpenAPI campusFixOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CampusFix API")
                .version("v1")
                .description("University complaint and service management system. "
                        + "Acting user is sent in the X-User-Id header (demo identity, see docs).")
                .contact(new Contact().name("Anis").url("https://github.com/Ar-5060/campusfix-fullstack")));
    }

    /** Adds an "X-User-Id" box in Swagger UI to every endpoint that uses @ActingUser. */
    @Bean
    public OperationCustomizer actingUserHeader() {
        return (operation, handlerMethod) -> {
            boolean usesActingUser = Arrays.stream(handlerMethod.getMethodParameters())
                    .anyMatch(p -> p.hasParameterAnnotation(ActingUser.class));
            if (usesActingUser) {
                operation.addParametersItem(new HeaderParameter()
                        .name(CurrentUserArgumentResolver.HEADER)
                        .description("Id of the acting user (demo identity). Seed: 1 = admin")
                        .required(true)
                        .schema(new IntegerSchema()));
            }
            return operation;
        };
    }
}
