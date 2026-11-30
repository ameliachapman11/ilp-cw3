package de.campusshop.catalog.exception;

/** Thrown when reading or writing the catalog store fails. Mapped to HTTP 500. */
public class StorageException extends RuntimeException {
    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
