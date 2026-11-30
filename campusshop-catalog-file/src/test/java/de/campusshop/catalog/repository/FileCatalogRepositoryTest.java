package de.campusshop.catalog.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import de.campusshop.catalog.config.CatalogProperties;
import de.campusshop.catalog.model.CatalogItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class FileCatalogRepositoryTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().addModule(new JavaTimeModule()).build();

    @TempDir
    Path tempDir;

    private FileCatalogRepository repository;

    @BeforeEach
    void setUp() {
        Path file = tempDir.resolve("catalog.json");
        repository = new FileCatalogRepository(objectMapper, new CatalogProperties(file.toString(), true));
        repository.load();
    }

    private CatalogItem item(String id, String sku, String category, String price, int stock) {
        return new CatalogItem(id, sku, "name-" + sku, category, new BigDecimal(price), stock,
                Instant.parse("2026-05-01T12:00:00Z"), Map.of());
    }

    @Test
    void savesAndFindsById() {
        repository.save(item("a", "BOOK-1", "Books", "10.00", 5), "{}");
        assertThat(repository.findById("a")).isPresent();
        assertThat(repository.findById("missing")).isEmpty();
    }

    @Test
    void filtersByCategoryPriceAndStock() {
        repository.save(item("a", "BOOK-1", "Books", "10.00", 5), "{}");
        repository.save(item("b", "BOOK-2", "Books", "40.00", 0), "{}");
        repository.save(item("c", "USB-1", "Accessories", "8.00", 3), "{}");

        List<CatalogItem> books = repository.findByFilter(
                new CatalogFilter("Books", new BigDecimal("5.00"), new BigDecimal("20.00"), true));
        assertThat(books).extracting(CatalogItem::itemId).containsExactly("a");
    }

    @Test
    void enforcesNothingButReportsSkuExistenceAndDeletes() {
        repository.save(item("a", "BOOK-1", "Books", "10.00", 5), "{}");
        assertThat(repository.existsBySku("book-1")).isTrue();
        assertThat(repository.deleteById("a")).isTrue();
        assertThat(repository.deleteById("a")).isFalse();
    }
}
