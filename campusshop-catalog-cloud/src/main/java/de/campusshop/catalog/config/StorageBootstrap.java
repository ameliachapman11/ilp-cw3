package de.campusshop.catalog.config;

import de.campusshop.catalog.repository.CloudCatalogRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;
import software.amazon.awssdk.services.dynamodb.waiters.DynamoDbWaiter;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;

/**
 * Creates the S3 bucket and DynamoDB table (with the category GSI) on startup, so the service is
 * usable against a fresh LocalStack without manual init scripts.
 */
@Component
public class StorageBootstrap {

    private static final Logger log = LoggerFactory.getLogger(StorageBootstrap.class);

    private final S3Client s3;
    private final DynamoDbClient dynamo;
    private final CatalogProperties props;

    public StorageBootstrap(S3Client s3, DynamoDbClient dynamo, CatalogProperties props) {
        this.s3 = s3;
        this.dynamo = dynamo;
        this.props = props;
    }

    @PostConstruct
    void bootstrap() {
        createBucket();
        createTable();
    }

    private void createBucket() {
        try {
            s3.createBucket(CreateBucketRequest.builder().bucket(props.bucket()).build());
            log.info("Created S3 bucket {}", props.bucket());
        } catch (BucketAlreadyOwnedByYouException ex) {
            log.info("S3 bucket {} already exists", props.bucket());
        }
    }

    private void createTable() {
        try {
            dynamo.createTable(CreateTableRequest.builder()
                    .tableName(props.table())
                    .billingMode(BillingMode.PAY_PER_REQUEST)
                    .attributeDefinitions(
                            AttributeDefinition.builder().attributeName("itemId")
                                    .attributeType(ScalarAttributeType.S).build(),
                            AttributeDefinition.builder().attributeName("category")
                                    .attributeType(ScalarAttributeType.S).build())
                    .keySchema(KeySchemaElement.builder().attributeName("itemId")
                            .keyType(KeyType.HASH).build())
                    .globalSecondaryIndexes(GlobalSecondaryIndex.builder()
                            .indexName(CloudCatalogRepository.CATEGORY_INDEX)
                            .keySchema(KeySchemaElement.builder().attributeName("category")
                                    .keyType(KeyType.HASH).build())
                            .projection(Projection.builder().projectionType(ProjectionType.ALL).build())
                            .build())
                    .build());
            try (DynamoDbWaiter waiter = dynamo.waiter()) {
                waiter.waitUntilTableExists(b -> b.tableName(props.table()));
            }
            log.info("Created DynamoDB table {}", props.table());
        } catch (ResourceInUseException ex) {
            log.info("DynamoDB table {} already exists", props.table());
        }
    }
}
