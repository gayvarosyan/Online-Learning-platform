package com.learnhub.enrollmentservice.ai;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

record ChatCompletionRequest(
        String model,
        List<ChatMessage> messages,
        double temperature,
        @JsonProperty("max_tokens") int maxTokens
) {
    record ChatMessage(String role, String content) {
    }
}
