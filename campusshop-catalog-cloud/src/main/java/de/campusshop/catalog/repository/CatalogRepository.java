package de.campusshop.catalog.repository;

import de.campusshop.catalog.model.CatalogItem;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction for the catalog. The service depends only on this interface; Scenario A
 * (file) and Scenario B (S3 + DynamoDB) are two implementations behind it.
 */
public interface CatalogRepository {

    /** @param rawJson the original submitted JSON, preserved verbatim by the cloud implementation. */
    CatalogItem save(CatalogItem item, String rawJson);

    Optional<CatalogItem> findById(String itemId);

    List<CatalogItem> findByFilter(CatalogFilter filter);

    /** The raw payload for an item (verbatim in Scenario B, re-serialised in Scenario A). */
    Optional<String> findRawJson(String itemId);

    boolean existsBySku(String sku);

    /** @return {@code true} if an item was removed, {@code false} if none existed. */
    boolean deleteById(String itemId);
}
