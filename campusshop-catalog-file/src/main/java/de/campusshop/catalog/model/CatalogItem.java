package de.campusshop.catalog.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/**
 * Internal catalog domain model. {@code itemId} is a generated UUID; {@code sku} is a product code.
 * {@code attributes} carries free-form partner attributes.
 */
public record CatalogItem(
        String itemId,
        String sku,
        String name,
        String category,
        BigDecimal price,
        int stockQuantity,
        Instant createdAt,
        Map<String, Object> attributes) {
}
