package com.learnhub.enrollmentservice.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EnrollmentEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.enrollment-created}")
    private String enrollmentCreatedTopic;

    public void publishEnrollmentCreated(EnrollmentCreatedEvent event) {
        log.info("Publishing EnrollmentCreatedEvent for enrollmentId={} to topic={}", event.enrollmentId(), enrollmentCreatedTopic);
        kafkaTemplate.send(enrollmentCreatedTopic, String.valueOf(event.enrollmentId()), event);
    }
}
