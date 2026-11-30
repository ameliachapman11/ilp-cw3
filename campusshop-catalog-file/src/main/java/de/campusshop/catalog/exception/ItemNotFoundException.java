package de.campusshop.catalog.exception;

/** Thrown when a catalog item id cannot be found. Mapped to HTTP 404. */
public class ItemNotFoundException extends RuntimeException {
    public ItemNotFoundException(String itemId) {
        super("Catalog item not found: " + itemId);
    }
}
