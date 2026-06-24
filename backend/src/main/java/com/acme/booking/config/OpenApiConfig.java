package com.acme.booking.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3 metadata for the generated Swagger UI / spec.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bookingOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Appointment Booking System API")
                        .description("Enterprise REST API for scheduling branch appointments.")
                        .version("v1")
                        .contact(new Contact().name("ACME Engineering").email("engineering@acme.com"))
                        .license(new License().name("Apache 2.0")));
    }
}
