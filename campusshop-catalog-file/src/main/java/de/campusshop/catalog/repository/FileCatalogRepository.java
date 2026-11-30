package de.campusshop.catalog.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.campusshop.catalog.config.CatalogProperties;
import de.campusshop.catalog.exception.StorageException;
import de.campusshop.catalog.model.CatalogItem;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Scenario A — a single JSON file plus an in-memory index.
 *
 * <p>The whole catalog is loaded into a {@link LinkedHashMap} on startup; lookups hit the map and
 * filters are stream operations over the in-memory values. Every mutation rewrites the file under a
 * lock so concurrent requests cannot interleave a partial write.
 *
 * <p>{@code findRawJson} re-serialises the stored record — Scenario A has no separately preserved
 * raw payload (contrast Scenario B, which returns the verbatim S3 object).
 */
@Repository
public class FileCatalogRepository implements CatalogRepository {

    private static final Logger log = LoggerFactory.getLogger(FileCatalogRepository.class);

    private final ObjectMapper objectMapper;
    private final Path storagePath;
    private final Map<String, CatalogItem> itemsById = new LinkedHashMap<>();
    private final Object lock = new Object();

    public FileCatalogRepository(ObjectMapper objectMapper, CatalogProperties properties) {
        this.objectMapper = objectMapper;
        this.storagePath = Path.of(properties.file());
    }

    @PostConstruct
    void load() {
        synchronized (lock) {
            try {
                if (storagePath.getParent() != null) {
                    Files.createDirectories(storagePath.getParent());
                }
                if (!Files.exists(storagePath)) {
                    Files.writeString(storagePath, "[]");
                }
                List<CatalogItem> existing =
                        objectMapper.readValue(storagePath.toFile(), new TypeReference<List<CatalogItem>>() {});
                itemsById.clear();
                for (CatalogItem item : existing) {
                    itemsById.put(item.itemId(), item);
                }
                log.info("Loaded {} catalog item(s) from {}", itemsById.size(), storagePath.toAbsolutePath());
            } catch (IOException ex) {
                throw new StorageException("Could not initialise catalog store at " + storagePath, ex);
            }
        }
    }

    @Override
    public CatalogItem save(CatalogItem item, String rawJson) {
        synchronized (lock) {
            itemsById.put(item.itemId(), item);
            flush();
            return item;
        }
    }

    @Override
    public Optional<CatalogItem> findById(String itemId) {
        synchronized (lock) {
            return Optional.ofNullable(itemsById.get(itemId));
        }
    }

    @Override
    public List<CatalogItem> findByFilter(CatalogFilter filter) {
        synchronized (lock) {
            return itemsById.values().stream().filter(filter::matches).toList();
        }
    }

    @Override
    public Optional<String> findRawJson(String itemId) {
        synchronized (lock) {
            CatalogItem item = itemsById.get(itemId);
            if (item == null) {
                return Optional.empty();
            }
            try {
                return Optional.of(objectMapper.writeValueAsString(item));
            } catch (JsonProcessingException ex) {
                throw new StorageException("Could not serialise catalog item " + itemId, ex);
            }
        }
    }

    @Override
    public boolean existsBySku(String sku) {
        synchronized (lock) {
            return itemsById.values().stream().anyMatch(i -> i.sku().equalsIgnoreCase(sku));
        }
    }

    @Override
    public boolean deleteById(String itemId) {
        synchronized (lock) {
            if (itemsById.remove(itemId) == null) {
                return false;
            }
            flush();
            return true;
        }
    }

    private void flush() {
        try {
            objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValue(storagePath.toFile(), new ArrayList<>(itemsById.values()));
        } catch (IOException ex) {
            throw new StorageException("Could not write catalog store at " + storagePath, ex);
        }
    }
}
