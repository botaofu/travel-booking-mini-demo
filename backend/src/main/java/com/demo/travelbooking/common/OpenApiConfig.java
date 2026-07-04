package com.demo.travelbooking.common;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI travelBookingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Travel Booking Mini Demo API")
                .description("Flight booking API with database-backed seat uniqueness.")
                .version("v1"));
    }
}
