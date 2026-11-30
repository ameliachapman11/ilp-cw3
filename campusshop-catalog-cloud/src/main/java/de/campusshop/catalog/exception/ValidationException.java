package de.campusshop.catalog.exception;

import java.util.List;

/** Thrown when the parsed request fails Bean Validation. Mapped to HTTP 400. */
public class ValidationException extends RuntimeException {

    private final List<String> errors;

    public ValidationException(String message, List<String> errors) {
        super(message);
        this.errors = errors;
    }

    public List<String> errors() {
        return errors;
    }
}
