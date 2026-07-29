package com.learnhub.chatservice.repository;

import com.learnhub.chatservice.entity.ConversationSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class ConversationSummaryRepository {

    private final DynamoDbTable<ConversationSummary> table;

    public List<ConversationSummary> findByUser(Long userId) {
        QueryConditional conditional = QueryConditional.keyEqualTo(Key.builder().partitionValue(userId).build());
        return table.query(conditional).items().stream().toList();
    }

    public Optional<ConversationSummary> find(Long userId, String conversationId) {
        return Optional.ofNullable(table.getItem(Key.builder().partitionValue(userId).sortValue(conversationId).build()));
    }

    public void save(ConversationSummary summary) {
        table.putItem(summary);
    }
}
