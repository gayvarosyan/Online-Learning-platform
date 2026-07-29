package com.learnhub.chatservice.config;

import com.learnhub.chatservice.entity.ChatMessage;
import com.learnhub.chatservice.entity.ConversationSummary;
import com.learnhub.chatservice.entity.UserPresence;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.URI;

@Configuration
@RequiredArgsConstructor
public class DynamoDbConfig {

    private final DynamoDbProperties properties;

    @Bean
    public DynamoDbClient dynamoDbClient() {
        var builder = DynamoDbClient.builder()
                .region(Region.of(properties.getRegion()))
                .credentialsProvider(DefaultCredentialsProvider.create());
        if (StringUtils.hasText(properties.getEndpoint())) {
            builder.endpointOverride(URI.create(properties.getEndpoint()));
        }
        return builder.build();
    }

    @Bean
    public DynamoDbEnhancedClient dynamoDbEnhancedClient(DynamoDbClient dynamoDbClient) {
        return DynamoDbEnhancedClient.builder().dynamoDbClient(dynamoDbClient).build();
    }

    @Bean
    public DynamoDbTable<ChatMessage> chatMessageTable(DynamoDbEnhancedClient enhancedClient) {
        return enhancedClient.table(properties.getMessagesTable(), TableSchema.fromBean(ChatMessage.class));
    }

    @Bean
    public DynamoDbTable<ConversationSummary> conversationSummaryTable(DynamoDbEnhancedClient enhancedClient) {
        return enhancedClient.table(properties.getConversationsTable(), TableSchema.fromBean(ConversationSummary.class));
    }

    @Bean
    public DynamoDbTable<UserPresence> userPresenceTable(DynamoDbEnhancedClient enhancedClient) {
        return enhancedClient.table(properties.getPresenceTable(), TableSchema.fromBean(UserPresence.class));
    }
}
