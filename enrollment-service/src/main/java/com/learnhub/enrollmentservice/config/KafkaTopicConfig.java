package com.learnhub.enrollmentservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@Profile("!test")
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.enrollment-created}")
    private String enrollmentCreatedTopic;

    @Bean
    public NewTopic enrollmentCreatedTopic() {
        return TopicBuilder.name(enrollmentCreatedTopic).partitions(1).replicas(1).build();
    }
}
