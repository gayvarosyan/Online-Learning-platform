package com.learnhub.courseservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.aws.s3")
public class S3Properties {

    private String bucket;
    private String region;
    private long signedUrlTtlMinutes = 15;
    private String endpoint;
    private String publicEndpoint;
}
