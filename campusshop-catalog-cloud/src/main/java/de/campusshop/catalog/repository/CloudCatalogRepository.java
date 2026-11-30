package de.campusshop.catalog.repository;

import de.campusshop.catalog.config.CatalogProperties;
import de.campusshop.catalog.model.CatalogItem;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Scenario B — raw item JSON in S3, queryable metadata in DynamoDB.
 *
 * <p>The raw payload is stored verbatim in S3 under {@code catalog/{itemId}.json}; the queryable
 * fields are an item in a DynamoDB table keyed by {@code itemId}, with a {@code category-index} GSI.
 * Category filtering uses a {@code query} on the GSI; with no category it falls back to a
 * {@code scan}. Price/stock are narrowed in code. The DynamoDB projection deliberately omits the
 * free-form {@code attributes} — those live only in the S3 raw payload.
 */
@Repository
public class CloudCatalogRepository implements CatalogRepository {

    public static final String CATEGORY_INDEX = "category-index";

    private final S3Client s3;
    private final DynamoDbClient dynamo;
    private final String bucket;
    private final String table;

    public CloudCatalogRepository(S3Client s3, DynamoDbClient dynamo, CatalogProperties props) {
        this.s3 = s3;
        this.dynamo = dynamo;
        this.bucket = props.bucket();
        this.table = props.table();
    }

    private String objectKey(String itemId) {
        return "catalog/" + itemId + ".json";
    }

    @Override
    public CatalogItem save(CatalogItem item, String rawJson) {
        // 1) preserve the original payload, unchanged, in S3
        s3.putObject(
                PutObjectRequest.builder()
                        .bucket(bucket).key(objectKey(item.itemId()))
                        .contentType("application/json").build(),
                RequestBody.fromString(rawJson, StandardCharsets.UTF_8));
        // 2) store queryable metadata in DynamoDB
        dynamo.putItem(PutItemRequest.builder().tableName(table).item(toItem(item)).build());
        return item;
    }

    @Override
    public Optional<CatalogItem> findById(String itemId) {
        Map<String, AttributeValue> item = dynamo.getItem(GetItemRequest.builder()
                .tableName(table)
                .key(Map.of("itemId", AttributeValue.fromS(itemId)))
                .build()).item();
        return (item == null || item.isEmpty()) ? Optional.empty() : Optional.of(fromItem(item));
    }

    @Override
    public List<CatalogItem> findByFilter(CatalogFilter filter) {
        List<CatalogItem> candidates;
        if (filter.category() != null) {
            // prefer a query on the category GSI over a full-table scan
            candidates = dynamo.query(QueryRequest.builder()
                            .tableName(table)
                            .indexName(CATEGORY_INDEX)
                            .keyConditionExpression("category = :c")
                            .expressionAttributeValues(Map.of(":c", AttributeValue.fromS(filter.category())))
                            .build())
                    .items().stream().map(this::fromItem).toList();
        } else {
            candidates = dynamo.scan(ScanRequest.builder().tableName(table).build())
                    .items().stream().map(this::fromItem).toList();
        }
        return candidates.stream().filter(filter::matches).toList();
    }

    @Override
    public Optional<String> findRawJson(String itemId) {
        try {
            ResponseBytes<GetObjectResponse> bytes = s3.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucket).key(objectKey(itemId)).build());
            return Optional.of(bytes.asUtf8String());
        } catch (NoSuchKeyException ex) {
            return Optional.empty();
        }
    }

    @Override
    public boolean existsBySku(String sku) {
        // No SKU index in this reference design — a scan with a filter. A production design would
        // add a sku GSI; this is one of the trade-offs CW3 asks you to evaluate.
        return !dynamo.scan(ScanRequest.builder()
                .tableName(table)
                .filterExpression("sku = :s")
                .expressionAttributeValues(Map.of(":s", AttributeValue.fromS(sku)))
                .build()).items().isEmpty();
    }

    @Override
    public boolean deleteById(String itemId) {
        Map<String, AttributeValue> deleted = dynamo.deleteItem(DeleteItemRequest.builder()
                .tableName(table)
                .key(Map.of("itemId", AttributeValue.fromS(itemId)))
                .returnValues(ReturnValue.ALL_OLD)
                .build()).attributes();
        boolean existed = deleted != null && !deleted.isEmpty();
        if (existed) {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(objectKey(itemId)).build());
        }
        return existed;
    }

    private Map<String, AttributeValue> toItem(CatalogItem i) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("itemId", AttributeValue.fromS(i.itemId()));
        item.put("sku", AttributeValue.fromS(i.sku()));
        item.put("name", AttributeValue.fromS(i.name()));
        item.put("category", AttributeValue.fromS(i.category()));
        item.put("price", AttributeValue.fromN(i.price().toPlainString()));
        item.put("stockQuantity", AttributeValue.fromN(Integer.toString(i.stockQuantity())));
        item.put("createdAt", AttributeValue.fromS(i.createdAt().toString()));
        item.put("rawObjectKey", AttributeValue.fromS(objectKey(i.itemId())));
        return item;
    }

    private CatalogItem fromItem(Map<String, AttributeValue> item) {
        return new CatalogItem(
                item.get("itemId").s(),
                item.get("sku").s(),
                item.get("name").s(),
                item.get("category").s(),
                new BigDecimal(item.get("price").n()),
                Integer.parseInt(item.get("stockQuantity").n()),
                Instant.parse(item.get("createdAt").s()),
                Map.of()); // free-form attributes live only in the S3 raw payload
    }
}
