package de.campusshop.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * CampusShop DataHub — Coursework 3, Scenario A (local JSON file persistence).
 *
 * <p>A single Spring Boot REST catalog service whose {@code CatalogRepository} is backed by one
 * local JSON file plus an in-memory index. It exposes the same contract as Scenario B (the
 * S3 + DynamoDB implementation); only the storage strategy differs.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CatalogApplication {
    public static void main(String[] args) {
        SpringApplication.run(CatalogApplication.class, args);
    }
}
