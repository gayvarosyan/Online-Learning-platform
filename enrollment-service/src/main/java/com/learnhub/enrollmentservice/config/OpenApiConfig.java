package com.learnhub.enrollmentservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI enrollmentServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Enrollment Service API")
                .description("Enrolls users into courses, coordinating user and course services")
                .version("1.0.0"));
    }
}
