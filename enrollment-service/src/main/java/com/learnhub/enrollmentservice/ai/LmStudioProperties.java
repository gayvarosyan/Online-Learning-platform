package com.learnhub.enrollmentservice.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.ai.lm-studio")
public record LmStudioProperties(
        String baseUrl,
        String model,
        int timeoutMillis,
        double temperature,
        int maxTokens
) {
    public LmStudioProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://127.0.0.1:1234";
        }
        if (model == null || model.isBlank()) {
            model = "local-model";
        }
        if (timeoutMillis <= 0) {
            timeoutMillis = 90000;
        }
        if (temperature <= 0) {
            temperature = 0.8;
        }
        if (maxTokens <= 0) {
            maxTokens = 1200;
        }
    }
}
