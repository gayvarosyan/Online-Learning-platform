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
public class ChatMessage {

    private String conversationId;
    private String sortKey;
    private String messageId;
    private Long senderId;
    private Long recipientId;
    private String content;
    private String attachmentKey;
    private String attachmentFileName;
    private String status;
    private String sentAt;
    private String editedAt;
    private boolean deleted;

    @DynamoDbPartitionKey
    public String getConversationId() {
        return conversationId;
    }

    @DynamoDbSortKey
    public String getSortKey() {
        return sortKey;
    }
}
