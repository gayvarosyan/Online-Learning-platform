package com.learnhub.courseservice.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClassGroupEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topics.class-group-invite-created}")
    private String classGroupInviteCreatedTopic;

    public void publishClassGroupInviteCreated(ClassGroupInviteCreatedEvent event) {
        log.info("Publishing ClassGroupInviteCreatedEvent for classGroupId={} to topic={}",
                event.classGroupId(), classGroupInviteCreatedTopic);
        kafkaTemplate.send(classGroupInviteCreatedTopic, String.valueOf(event.classGroupId()), event);
    }
}
