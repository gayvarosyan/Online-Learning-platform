package com.learnhub.notificationservice.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.ses.SesClient;

import java.net.URI;

@Configuration
@RequiredArgsConstructor
public class SesConfig {

    private final SesProperties sesProperties;

    @Bean
    public SesClient sesClient() {
        var builder = SesClient.builder()
                .region(Region.of(sesProperties.getRegion()))
                .credentialsProvider(DefaultCredentialsProvider.create());
        if (StringUtils.hasText(sesProperties.getEndpoint())) {
            builder.endpointOverride(URI.create(sesProperties.getEndpoint()));
        }
        return builder.build();
    }
}
