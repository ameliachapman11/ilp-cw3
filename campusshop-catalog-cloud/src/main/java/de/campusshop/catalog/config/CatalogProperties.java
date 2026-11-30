package de.campusshop.catalog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalised configuration for Scenario B (S3 + DynamoDB via LocalStack).
 *
 * @param mode                 storage mode marker ({@code aws})
 * @param endpoint             AWS / LocalStack endpoint
 * @param region               AWS region
 * @param accessKey            AWS access key (any value for LocalStack)
 * @param secretKey            AWS secret key (any value for LocalStack)
 * @param bucket               S3 bucket holding the raw item JSON
 * @param table                DynamoDB table holding queryable metadata
 * @param enforceSkuUniqueness reject an item whose SKU already exists (HTTP 409)
 */
@ConfigurationProperties(prefix = "app.catalog")
public record CatalogProperties(
        String mode,
        String endpoint,
        String region,
        String accessKey,
        String secretKey,
        String bucket,
        String table,
        boolean enforceSkuUniqueness) {
}
