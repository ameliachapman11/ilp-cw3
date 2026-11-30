package de.campusshop.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end happy + failure paths through the real Spring context, persisting to a temp JSON file.
 * The itemId is a service-generated UUID, captured from the create response and reused.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CatalogIntegrationTest {

    private static final String ITEM = """
            { "sku": "BOOK-1", "name": "Clean Code", "category": "Books", "price": 32.50,
              "stockQuantity": 120, "attributes": { "author": "Robert C. Martin" } }""";

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void storageProperties(DynamicPropertyRegistry registry) {
        registry.add("app.catalog.file", () -> tempDir.resolve("catalog.json").toString());
    }

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static String itemId;

    @Test
    @Order(1)
    void createsItem() throws Exception {
        MvcResult result = mockMvc.perform(post("/catalog/items").contentType(APPLICATION_JSON).content(ITEM))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemId").exists())
                .andExpect(jsonPath("$.sku").value("BOOK-1"))
                .andExpect(jsonPath("$.attributes.author").value("Robert C. Martin"))
                .andReturn();
        itemId = objectMapper.readTree(result.getResponse().getContentAsString()).get("itemId").asText();
        assertThat(itemId).isNotBlank();
    }

    @Test
    @Order(2)
    void getsById() throws Exception {
        mockMvc.perform(get("/catalog/items/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("BOOK-1"));
    }

    @Test
    @Order(3)
    void filtersByCategoryPriceStock() throws Exception {
        mockMvc.perform(get("/catalog/items?category=Books&minPrice=10&maxPrice=50&inStock=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @Order(4)
    void rawPreservesAttributes() throws Exception {
        mockMvc.perform(get("/catalog/items/{id}/raw", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attributes.author").value("Robert C. Martin"));
    }

    @Test
    @Order(5)
    void rejectsDuplicateSku() throws Exception {
        mockMvc.perform(post("/catalog/items").contentType(APPLICATION_JSON).content(ITEM))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_SKU"));
    }

    @Test
    @Order(6)
    void rejectsInvalidInput() throws Exception {
        String invalid = "{ \"sku\": \"\", \"name\": \"x\", \"category\": \"Books\", \"price\": -1, \"stockQuantity\": 1 }";
        mockMvc.perform(post("/catalog/items").contentType(APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @Order(7)
    void deletesThenReturns404() throws Exception {
        mockMvc.perform(delete("/catalog/items/{id}", itemId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/catalog/items/{id}", itemId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ITEM_NOT_FOUND"));
    }
}
