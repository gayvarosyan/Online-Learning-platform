package com.learnhub.userservice.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.user-created}")
    private String userCreatedTopic;

    @Value("${app.kafka.topics.password-reset-requested}")
    private String passwordResetRequestedTopic;

    public void publishUserCreated(UserCreatedEvent event) {
        log.info("Publishing UserCreatedEvent for userId={} to topic={}", event.userId(), userCreatedTopic);
        kafkaTemplate.send(userCreatedTopic, String.valueOf(event.userId()), event);
    }

    public void publishPasswordResetRequested(PasswordResetRequestedEvent event) {
        log.info("Publishing PasswordResetRequestedEvent for userId={} to topic={}", event.userId(), passwordResetRequestedTopic);
        kafkaTemplate.send(passwordResetRequestedTopic, String.valueOf(event.userId()), event);
    }
}
