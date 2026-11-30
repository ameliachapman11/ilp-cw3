package de.campusshop.catalog.service;

import de.campusshop.catalog.dto.CatalogItemRequest;
import de.campusshop.catalog.dto.CatalogItemResponse;
import de.campusshop.catalog.exception.DuplicateSkuException;
import de.campusshop.catalog.exception.ItemNotFoundException;
import de.campusshop.catalog.mapper.CatalogMapper;
import de.campusshop.catalog.model.CatalogItem;
import de.campusshop.catalog.repository.CatalogFilter;
import de.campusshop.catalog.repository.CatalogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Coordinates catalog item creation, lookup, filtering and deletion. Business rules (id generation,
 * SKU-uniqueness) live here; storage detail lives behind {@link CatalogRepository}. This class is
 * identical in both scenarios — only the injected repository differs.
 */
@Service
public class CatalogService {

    private static final Logger log = LoggerFactory.getLogger(CatalogService.class);

    private final CatalogRepository repository;
    private final CatalogMapper mapper;
    private final Clock clock;
    private final boolean enforceSkuUniqueness;

    public CatalogService(CatalogRepository repository, CatalogMapper mapper, Clock clock,
                          @Value("${app.catalog.enforce-sku-uniqueness:true}") boolean enforceSkuUniqueness) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
        this.enforceSkuUniqueness = enforceSkuUniqueness;
    }

    public CatalogItemResponse create(CatalogItemRequest request, String rawJson) {
        if (enforceSkuUniqueness && repository.existsBySku(request.sku())) {
            log.warn("Rejected duplicate sku={}", request.sku());
            throw new DuplicateSkuException(request.sku());
        }
        String itemId = UUID.randomUUID().toString();
        CatalogItem item = mapper.toDomain(request, itemId, clock.instant());
        repository.save(item, rawJson);
        log.info("Stored catalog item itemId={} sku={} category={}", itemId, item.sku(), item.category());
        return mapper.toResponse(item);
    }

    public CatalogItemResponse getById(String itemId) {
        return repository.findById(itemId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ItemNotFoundException(itemId));
    }

    public List<CatalogItemResponse> find(CatalogFilter filter) {
        return repository.findByFilter(filter).stream().map(mapper::toResponse).toList();
    }

    public String getRawJson(String itemId) {
        return repository.findRawJson(itemId).orElseThrow(() -> new ItemNotFoundException(itemId));
    }

    public void delete(String itemId) {
        if (!repository.deleteById(itemId)) {
            throw new ItemNotFoundException(itemId);
        }
        log.info("Deleted catalog item itemId={}", itemId);
    }
}
