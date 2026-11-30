package de.campusshop.catalog.mapper;

import de.campusshop.catalog.dto.CatalogItemRequest;
import de.campusshop.catalog.dto.CatalogItemResponse;
import de.campusshop.catalog.model.CatalogItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogMapperTest {

    private final CatalogMapper mapper = new CatalogMapper();

    @Test
    void mapsRequestToDomainAndBack() {
        CatalogItemRequest request = new CatalogItemRequest(
                " BOOK-1 ", "Clean Code", "Books", new BigDecimal("32.50"), 120,
                Map.of("author", "Robert C. Martin"));
        Instant now = Instant.parse("2026-05-01T12:00:00Z");

        CatalogItem item = mapper.toDomain(request, "11111111-1111-4111-8111-111111111111", now);

        assertThat(item.itemId()).isEqualTo("11111111-1111-4111-8111-111111111111");
        assertThat(item.sku()).isEqualTo("BOOK-1");          // trimmed
        assertThat(item.createdAt()).isEqualTo(now);

        CatalogItemResponse response = mapper.toResponse(item);
        assertThat(response.sku()).isEqualTo("BOOK-1");
        assertThat(response.attributes()).containsEntry("author", "Robert C. Martin");
    }

    @Test
    void omitsEmptyAttributes() {
        CatalogItem item = new CatalogItem(
                "id", "SKU", "n", "c", BigDecimal.ONE, 1, Instant.now(), Map.of());
        assertThat(mapper.toResponse(item).attributes()).isNull();
    }
}
