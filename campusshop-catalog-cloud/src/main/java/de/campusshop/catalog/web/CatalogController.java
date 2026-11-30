package de.campusshop.catalog.web;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.campusshop.catalog.dto.CatalogItemRequest;
import de.campusshop.catalog.dto.CatalogItemResponse;
import de.campusshop.catalog.exception.ValidationException;
import de.campusshop.catalog.repository.CatalogFilter;
import de.campusshop.catalog.service.CatalogService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** REST API for the CampusShop catalog service (identical contract in both scenarios). */
@RestController
@RequestMapping("/catalog/items")
public class CatalogController {

    private final CatalogService service;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    public CatalogController(CatalogService service, ObjectMapper objectMapper, Validator validator) {
        this.service = service;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    /**
     * Create a catalog item. The body is read as text first so the original payload can be
     * preserved unchanged (Scenario B stores it verbatim in S3), then parsed and validated.
     */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CatalogItemResponse> create(@RequestBody String rawBody) throws JsonProcessingException {
        CatalogItemRequest request = objectMapper.readValue(rawBody, CatalogItemRequest.class);
        validate(request);
        CatalogItemResponse response = service.create(request, rawBody);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{itemId}")
    public CatalogItemResponse get(@PathVariable String itemId) {
        return service.getById(itemId);
    }

    @GetMapping(value = "/{itemId}/raw", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> getRaw(@PathVariable String itemId) {
        return ResponseEntity.ok(service.getRawJson(itemId));
    }

    @GetMapping
    public List<CatalogItemResponse> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Boolean inStock) {
        return service.find(new CatalogFilter(category, minPrice, maxPrice, inStock));
    }

    @DeleteMapping("/{itemId}")
    public ResponseEntity<Void> delete(@PathVariable String itemId) {
        service.delete(itemId);
        return ResponseEntity.noContent().build();
    }

    private void validate(CatalogItemRequest request) {
        Set<ConstraintViolation<CatalogItemRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            List<String> messages = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .toList();
            throw new ValidationException("Request validation failed", messages);
        }
    }
}
