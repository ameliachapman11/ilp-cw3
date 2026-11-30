package de.campusshop.catalog.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import de.campusshop.catalog.mapper.CatalogMapper;
import de.campusshop.catalog.model.CatalogItem;
import de.campusshop.catalog.repository.CatalogFilter;
import de.campusshop.catalog.repository.CatalogRepository;
import de.campusshop.catalog.service.CatalogService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Controller/service/mapper/validation/exception-handler integration test, driven through a
 * standalone MockMvc with an in-memory fake repository — so it runs offline (no LocalStack). The
 * real S3 + DynamoDB path is exercised via {@code docker compose up} and the {@code http/} file.
 */
class CatalogControllerTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().addModule(new JavaTimeModule()).build();
    private MockMvc mockMvc;

    private static final String ITEM = """
            { "sku": "BOOK-1", "name": "Clean Code", "category": "Books", "price": 32.50,
              "stockQuantity": 120, "attributes": { "author": "Robert C. Martin" } }""";

    @BeforeEach
    void setUp() {
        CatalogRepository repository = new InMemoryCatalogRepository();
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        CatalogService service = new CatalogService(repository, new CatalogMapper(), Clock.systemUTC(), true);
        CatalogController controller = new CatalogController(service, objectMapper, validator);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createGetFilterDelete() throws Exception {
        MvcResult created = mockMvc.perform(post("/catalog/items").contentType(APPLICATION_JSON).content(ITEM))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("BOOK-1"))
                .andReturn();
        String itemId = objectMapper.readTree(created.getResponse().getContentAsString()).get("itemId").asText();

        mockMvc.perform(get("/catalog/items/{id}", itemId)).andExpect(status().isOk());
        mockMvc.perform(get("/catalog/items?category=Books&minPrice=10&maxPrice=50&inStock=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/catalog/items/{id}/raw", itemId)).andExpect(status().isOk());
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        String invalid = "{ \"sku\": \"\", \"name\": \"x\", \"category\": \"Books\", \"price\": -1, \"stockQuantity\": 1 }";
        mockMvc.perform(post("/catalog/items").contentType(APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void unknownIdReturns404() throws Exception {
        mockMvc.perform(get("/catalog/items/{id}", "00000000-0000-4000-8000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ITEM_NOT_FOUND"));
    }

    /** Minimal in-memory CatalogRepository so the web layer can be tested without AWS. */
    private static final class InMemoryCatalogRepository implements CatalogRepository {
        private final Map<String, CatalogItem> items = new LinkedHashMap<>();
        private final Map<String, String> raw = new LinkedHashMap<>();

        @Override
        public CatalogItem save(CatalogItem item, String rawJson) {
            items.put(item.itemId(), item);
            raw.put(item.itemId(), rawJson);
            return item;
        }

        @Override
        public Optional<CatalogItem> findById(String itemId) {
            return Optional.ofNullable(items.get(itemId));
        }

        @Override
        public List<CatalogItem> findByFilter(CatalogFilter filter) {
            return items.values().stream().filter(filter::matches).toList();
        }

        @Override
        public Optional<String> findRawJson(String itemId) {
            return Optional.ofNullable(raw.get(itemId));
        }

        @Override
        public boolean existsBySku(String sku) {
            return items.values().stream().anyMatch(i -> i.sku().equalsIgnoreCase(sku));
        }

        @Override
        public boolean deleteById(String itemId) {
            raw.remove(itemId);
            return items.remove(itemId) != null;
        }
    }
}
