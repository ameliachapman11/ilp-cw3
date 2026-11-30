package de.campusshop.catalog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalised configuration for Scenario A (file storage).
 *
 * @param file                 path to the JSON file that holds the whole catalog
 * @param enforceSkuUniqueness reject an item whose SKU already exists (HTTP 409)
 */
@ConfigurationProperties(prefix = "app.catalog")
public record CatalogProperties(String file, boolean enforceSkuUniqueness) {
}
