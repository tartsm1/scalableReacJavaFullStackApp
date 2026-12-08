package com.krabi;

import java.net.URI;
import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@ApplicationScoped
public class DynamoDBClientProvider {

    private static final Logger logger = LoggerFactory.getLogger(DynamoDBClientProvider.class);

    private final Optional<String> endpoint;
    private final Optional<String> regionName;

    @Inject
    public DynamoDBClientProvider(
            @ConfigProperty(name = "DYNAMODB_ENDPOINT") Optional<String> endpoint,
            @ConfigProperty(name = "AWS_REGION") Optional<String> regionName) {
        this.endpoint = endpoint;
        this.regionName = regionName;
    }

    @Produces
    @ApplicationScoped
    public DynamoDbClient dynamoDbClient() {
        Region region = regionName.map(Region::of).orElse(Region.EU_NORTH_1);
        logger.info("endpoint: {}", endpoint.orElse(null));
        logger.info("region: {}", region);

        var builder = DynamoDbClient.builder()
                .region(region)
                // AWS: default provider chain (supports EC2 IAM roles);
                // local/dev: dummy credentials via env variables
                .credentialsProvider(DefaultCredentialsProvider.builder().build());

        if (endpoint.isPresent()) {
            builder = builder.endpointOverride(URI.create(endpoint.get()));
        }
        return builder.build();
    }

    void close(@Disposes DynamoDbClient client) {
        client.close();
    }
}
