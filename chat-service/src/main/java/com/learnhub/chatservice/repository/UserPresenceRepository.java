package com.learnhub.chatservice.repository;

import com.learnhub.chatservice.entity.UserPresence;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class UserPresenceRepository {

    private final DynamoDbTable<UserPresence> table;

    public Optional<UserPresence> find(Long userId) {
        return Optional.ofNullable(table.getItem(Key.builder().partitionValue(userId).build()));
    }

    public void save(UserPresence presence) {
        table.putItem(presence);
    }
}
