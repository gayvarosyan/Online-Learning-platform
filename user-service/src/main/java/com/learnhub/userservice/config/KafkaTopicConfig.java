package com.learnhub.userservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@Profile("!test")
public class KafkaTopicConfig {

    @Value("${app.kafka.topics.user-created}")
    private String userCreatedTopic;

    @Value("${app.kafka.topics.password-reset-requested}")
    private String passwordResetRequestedTopic;

    @Bean
    public NewTopic userCreatedTopic() {
        return TopicBuilder.name(userCreatedTopic).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic passwordResetRequestedTopic() {
        return TopicBuilder.name(passwordResetRequestedTopic).partitions(1).replicas(1).build();
    }
}
