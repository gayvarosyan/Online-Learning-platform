package com.learnhub.chatservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI chatServiceOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Chat Service API")
                .description("Student <-> Instructor real-time messaging over DynamoDB and WebSocket")
                .version("1.0.0"));
    }
}
