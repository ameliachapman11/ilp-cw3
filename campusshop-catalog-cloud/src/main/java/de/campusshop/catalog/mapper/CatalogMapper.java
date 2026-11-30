package de.campusshop.catalog.mapper;

import de.campusshop.catalog.dto.CatalogItemRequest;
import de.campusshop.catalog.dto.CatalogItemResponse;
import de.campusshop.catalog.model.CatalogItem;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

/** Maps between the request DTO, the domain model and the response DTO. */
@Component
public class CatalogMapper {

    public CatalogItem toDomain(CatalogItemRequest request, String itemId, Instant createdAt) {
        return new CatalogItem(
                itemId,
                request.sku().trim(),
                request.name(),
                request.category(),
                request.price(),
                request.stockQuantity(),
                createdAt,
                request.attributes() == null ? Map.of() : request.attributes());
    }

    public CatalogItemResponse toResponse(CatalogItem item) {
        Map<String, Object> attributes =
                (item.attributes() == null || item.attributes().isEmpty()) ? null : item.attributes();
        return new CatalogItemResponse(
                item.itemId(), item.sku(), item.name(), item.category(),
                item.price(), item.stockQuantity(), item.createdAt(), attributes);
    }
}
