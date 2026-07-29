package com.learnhub.chatservice.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbBean
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationSummary {

    private Long userId;
    private String conversationId;
    private Long otherUserId;
    private String lastMessagePreview;
    private String lastMessageAt;
    private int unreadCount;

    @DynamoDbPartitionKey
    public Long getUserId() {
        return userId;
    }

    @DynamoDbSortKey
    public String getConversationId() {
        return conversationId;
    }
}
