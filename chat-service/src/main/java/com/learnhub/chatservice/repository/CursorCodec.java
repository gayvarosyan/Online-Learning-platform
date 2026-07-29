package com.learnhub.chatservice.repository;

import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component
public class CursorCodec {

    public String encode(Map<String, AttributeValue> lastEvaluatedKey) {
        if (lastEvaluatedKey == null || lastEvaluatedKey.isEmpty()) {
            return null;
        }
        String raw = lastEvaluatedKey.get("conversationId").s() + "|" + lastEvaluatedKey.get("sortKey").s();
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public Map<String, AttributeValue> decode(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
        String[] parts = raw.split("\\|", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid pagination cursor");
        }
        Map<String, AttributeValue> key = new HashMap<>();
        key.put("conversationId", AttributeValue.builder().s(parts[0]).build());
        key.put("sortKey", AttributeValue.builder().s(parts[1]).build());
        return key;
    }
}
