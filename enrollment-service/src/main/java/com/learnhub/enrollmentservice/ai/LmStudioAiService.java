package com.learnhub.enrollmentservice.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.ClientHttpRequestFactories;
import org.springframework.boot.web.client.ClientHttpRequestFactorySettings;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@EnableConfigurationProperties(LmStudioProperties.class)
public class LmStudioAiService implements AiTextGenerationService {

    private final RestClient restClient;
    private final LmStudioProperties properties;

    public LmStudioAiService(LmStudioProperties properties) {
        this.properties = properties;
        var requestFactory = ClientHttpRequestFactories.get(ClientHttpRequestFactorySettings.DEFAULTS
                .withConnectTimeout(Duration.ofMillis(properties.timeoutMillis()))
                .withReadTimeout(Duration.ofMillis(properties.timeoutMillis())));
        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public Optional<String> generate(String prompt) {
        try {
            ChatCompletionRequest request = new ChatCompletionRequest(
                    properties.model(),
                    List.of(new ChatCompletionRequest.ChatMessage("user", prompt)),
                    properties.temperature(),
                    properties.maxTokens());

            ChatCompletionResponse response = restClient.post()
                    .uri("/v1/chat/completions")
                    .body(request)
                    .retrieve()
                    .body(ChatCompletionResponse.class);

            if (response == null || response.choices() == null || response.choices().isEmpty()) {
                return Optional.empty();
            }

            String content = response.choices().get(0).message().content();
            return content == null || content.isBlank() ? Optional.empty() : Optional.of(content.trim());
        } catch (Exception e) {
            log.warn("LM Studio text generation failed, falling back to defaults: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
