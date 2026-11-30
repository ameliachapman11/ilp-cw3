package de.campusshop.catalog.repository;

import de.campusshop.catalog.model.CatalogItem;

import java.math.BigDecimal;

/** Query filter for the catalog list endpoint. Any field may be {@code null} (ignored). */
public record CatalogFilter(String category, BigDecimal minPrice, BigDecimal maxPrice, Boolean inStock) {

    public boolean isEmpty() {
        return category == null && minPrice == null && maxPrice == null && inStock == null;
    }

    /** Whether the given item satisfies every non-null part of this filter. */
    public boolean matches(CatalogItem item) {
        if (category != null && !category.equalsIgnoreCase(item.category())) {
            return false;
        }
        if (minPrice != null && item.price().compareTo(minPrice) < 0) {
            return false;
        }
        if (maxPrice != null && item.price().compareTo(maxPrice) > 0) {
            return false;
        }
        if (inStock != null && inStock && item.stockQuantity() <= 0) {
            return false;
        }
        return true;
    }
}
