package com.learnhub.chatservice.repository;

import com.learnhub.chatservice.entity.ChatMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ChatMessageRepository {

    private final DynamoDbTable<ChatMessage> table;
    private final CursorCodec cursorCodec;

    public ChatMessage save(ChatMessage message) {
        table.putItem(message);
        return message;
    }

    public void update(ChatMessage message) {
        table.updateItem(message);
    }

    public MessagePage queryByConversation(String conversationId, String cursor, int limit) {
        QueryConditional conditional = QueryConditional.keyEqualTo(Key.builder().partitionValue(conversationId).build());
        QueryEnhancedRequest.Builder requestBuilder = QueryEnhancedRequest.builder()
                .queryConditional(conditional)
                .scanIndexForward(false)
                .limit(limit);
        Map<String, AttributeValue> exclusiveStartKey = cursorCodec.decode(cursor);
        if (exclusiveStartKey != null) {
            requestBuilder.exclusiveStartKey(exclusiveStartKey);
        }

        Iterator<Page<ChatMessage>> pages = table.query(requestBuilder.build()).iterator();
        if (!pages.hasNext()) {
            return new MessagePage(List.of(), null, false);
        }
        Page<ChatMessage> page = pages.next();
        String nextCursor = cursorCodec.encode(page.lastEvaluatedKey());
        return new MessagePage(page.items(), nextCursor, nextCursor != null);
    }

    public List<ChatMessage> findUnreadForRecipient(String conversationId, Long recipientId) {
        QueryConditional conditional = QueryConditional.keyEqualTo(Key.builder().partitionValue(conversationId).build());
        return table.query(conditional).items().stream()
                .filter(m -> recipientId.equals(m.getRecipientId()) && !"READ".equals(m.getStatus()))
                .toList();
    }

    public Optional<ChatMessage> findByMessageId(String conversationId, String messageId) {
        QueryConditional conditional = QueryConditional.keyEqualTo(Key.builder().partitionValue(conversationId).build());
        return table.query(conditional).items().stream()
                .filter(m -> messageId.equals(m.getMessageId()))
                .findFirst();
    }
}
