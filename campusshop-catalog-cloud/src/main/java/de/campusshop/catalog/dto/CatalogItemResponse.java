package de.campusshop.catalog.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

/** Outbound catalog item representation. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CatalogItemResponse(
        String itemId,
        String sku,
        String name,
        String category,
        BigDecimal price,
        int stockQuantity,
        Instant createdAt,
        Map<String, Object> attributes) {
}
