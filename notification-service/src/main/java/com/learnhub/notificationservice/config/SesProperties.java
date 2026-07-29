package com.learnhub.notificationservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.aws.ses")
public class SesProperties {

    private String region;
    private String fromAddress;
    private String endpoint;
}
