package de.campusshop.catalog.exception;

/** Thrown when an item reuses an existing SKU and uniqueness is enforced. Mapped to HTTP 409. */
public class DuplicateSkuException extends RuntimeException {
    public DuplicateSkuException(String sku) {
        super("Catalog item already exists for sku: " + sku);
    }
}
