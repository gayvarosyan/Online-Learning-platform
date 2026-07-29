package com.learnhub.chatservice.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.aws.dynamodb")
public class DynamoDbProperties {

    private String region;
    private String endpoint;
    private String messagesTable = "chat_messages";
    private String conversationsTable = "chat_conversations";
    private String presenceTable = "chat_presence";
}
