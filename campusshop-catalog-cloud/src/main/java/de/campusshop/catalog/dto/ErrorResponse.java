package de.campusshop.catalog.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/** Stable error response shape returned for all failures. */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorResponse(String code, String message, Instant timestamp, List<String> errors) {

    public ErrorResponse(String code, String message) {
        this(code, message, Instant.now(), List.of());
    }

    public ErrorResponse(String code, String message, List<String> errors) {
        this(code, message, Instant.now(), errors);
    }
}
