package com.learnhub.chatservice.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

@Slf4j
@Component
@RequiredArgsConstructor
public class DynamoDbTableInitializer implements CommandLineRunner {

    private final DynamoDbClient dynamoDbClient;
    private final DynamoDbProperties properties;

    @Override
    public void run(String... args) {
        ensureTable(properties.getMessagesTable(), "conversationId", ScalarAttributeType.S, "sortKey", ScalarAttributeType.S);
        ensureTable(properties.getConversationsTable(), "userId", ScalarAttributeType.N, "conversationId", ScalarAttributeType.S);
        ensureTable(properties.getPresenceTable(), "userId", ScalarAttributeType.N);
    }

    private void ensureTable(String tableName, String partitionKey, ScalarAttributeType partitionType,
                              String sortKey, ScalarAttributeType sortType) {
        if (tableExists(tableName)) {
            return;
        }
        try {
            dynamoDbClient.createTable(CreateTableRequest.builder()
                    .tableName(tableName)
                    .billingMode(BillingMode.PAY_PER_REQUEST)
                    .attributeDefinitions(
                            AttributeDefinition.builder().attributeName(partitionKey).attributeType(partitionType).build(),
                            AttributeDefinition.builder().attributeName(sortKey).attributeType(sortType).build())
                    .keySchema(
                            KeySchemaElement.builder().attributeName(partitionKey).keyType(KeyType.HASH).build(),
                            KeySchemaElement.builder().attributeName(sortKey).keyType(KeyType.RANGE).build())
                    .build());
            log.info("Created DynamoDB table {}", tableName);
        } catch (Exception e) {
            log.warn("Could not create DynamoDB table {}: {}", tableName, e.getMessage());
        }
    }

    private void ensureTable(String tableName, String partitionKey, ScalarAttributeType partitionType) {
        if (tableExists(tableName)) {
            return;
        }
        try {
            dynamoDbClient.createTable(CreateTableRequest.builder()
                    .tableName(tableName)
                    .billingMode(BillingMode.PAY_PER_REQUEST)
                    .attributeDefinitions(
                            AttributeDefinition.builder().attributeName(partitionKey).attributeType(partitionType).build())
                    .keySchema(
                            KeySchemaElement.builder().attributeName(partitionKey).keyType(KeyType.HASH).build())
                    .build());
            log.info("Created DynamoDB table {}", tableName);
        } catch (Exception e) {
            log.warn("Could not create DynamoDB table {}: {}", tableName, e.getMessage());
        }
    }

    private boolean tableExists(String tableName) {
        try {
            dynamoDbClient.describeTable(DescribeTableRequest.builder().tableName(tableName).build());
            return true;
        } catch (ResourceNotFoundException e) {
            return false;
        } catch (Exception e) {
            log.warn("Could not check DynamoDB table {}: {}", tableName, e.getMessage());
            return true;
        }
    }
}
