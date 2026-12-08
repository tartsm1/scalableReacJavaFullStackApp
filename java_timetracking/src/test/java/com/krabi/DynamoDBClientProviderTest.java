package com.krabi;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

class DynamoDBClientProviderTest {

    @Test
    void dynamoDbClient_ShouldReturnNonNullClient_WithDefaults() {
        DynamoDBClientProvider provider = new DynamoDBClientProvider(Optional.empty(), Optional.empty());
        try (DynamoDbClient client = provider.dynamoDbClient()) {
            assertNotNull(client);
        }
    }

    @Test
    void dynamoDbClient_ShouldReturnNonNullClient_WithEndpointOverride() {
        DynamoDBClientProvider provider = new DynamoDBClientProvider(
                Optional.of("http://localhost:8000"), Optional.of("eu-north-1"));
        try (DynamoDbClient client = provider.dynamoDbClient()) {
            assertNotNull(client);
        }
    }
}
