package de.campusshop.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * CampusShop DataHub — Coursework 3, Scenario B (S3 + DynamoDB).
 *
 * <p>A single Spring Boot REST catalog service whose {@code CatalogRepository} stores the raw item
 * JSON in S3 and queryable metadata in DynamoDB (via LocalStack). It exposes the same contract as
 * Scenario A (the local-file implementation); only the storage strategy differs.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class CatalogApplication {
    public static void main(String[] args) {
        SpringApplication.run(CatalogApplication.class, args);
    }
}
