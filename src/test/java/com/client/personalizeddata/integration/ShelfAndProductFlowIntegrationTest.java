package com.client.personalizeddata.integration;

import com.client.personalizeddata.dto.*;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ShelfAndProductFlowIntegrationTest extends AbstractIntegrationTest {

    @Test
    void ingestsShelfAndReturnsItOrderedByRelevancy() {
        ShelfRequest shelf = new ShelfRequest("S-1000", List.of(
                new ShelfItem("MB-1", 31.0),
                new ShelfItem("BB-1", 55.0),
                new ShelfItem("MD-1", 73.0)
        ));

        ResponseEntity<Void> putResponse = restTemplate.postForEntity(
                baseUrl("/internal/v1/shelves"), new HttpEntity<>(shelf), Void.class);
        assertThat(putResponse.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        ShopperProductsListResponse result = restTemplate.getForObject(
                baseUrl("/api/v1/shoppers/S-1000/products"), ShopperProductsListResponse.class);

        assertThat(result.products()).extracting(ShopperProductResponse::productId)
                .containsExactly("MD-1", "BB-1", "MB-1"); // descending relevancy
    }

    @Test
    void replacingShelfRemovesPreviousEntries() {
        restTemplate.postForEntity(baseUrl("/internal/v1/shelves"), new HttpEntity<>(
                new ShelfRequest("S-2000", List.of(new ShelfItem("OLD-1", 10.0)))), Void.class);

        restTemplate.postForEntity(baseUrl("/internal/v1/shelves"), new HttpEntity<>(
                new ShelfRequest("S-2000", List.of(new ShelfItem("NEW-1", 20.0)))), Void.class);

        ShopperProductsListResponse result = restTemplate.getForObject(
                baseUrl("/api/v1/shoppers/S-2000/products"), ShopperProductsListResponse.class);

        assertThat(result.products()).extracting(ShopperProductResponse::productId)
                .containsExactly("NEW-1");
    }

    @Test
    void lateArrivingProductMetadataBackfillsExistingShelfEntries() {
        // Shelf arrives first, referencing a product with no metadata yet.
        restTemplate.postForEntity(baseUrl("/internal/v1/shelves"), new HttpEntity<>(
                new ShelfRequest("S-3000", List.of(new ShelfItem("BB-9", 42.0)))), Void.class);

        ShopperProductsListResponse before = restTemplate.getForObject(
                baseUrl("/api/v1/shoppers/S-3000/products"), ShopperProductsListResponse.class);
        assertThat(before.products().get(0).category()).isNull();

        // Metadata arrives late.
        restTemplate.postForEntity(baseUrl("/internal/v1/products"), new HttpEntity<>(
                new ProductMetadataRequest("BB-9", "Babies", "Babyom")), Void.class);

        ShopperProductsListResponse after = restTemplate.getForObject(
                baseUrl("/api/v1/shoppers/S-3000/products"), ShopperProductsListResponse.class);
        assertThat(after.products().get(0).category()).isEqualTo("Babies");
        assertThat(after.products().get(0).brand()).isEqualTo("Babyom");
    }

    @Test
    void filtersByCategoryAndBrand() {
        restTemplate.postForEntity(baseUrl("/internal/v1/products"), new HttpEntity<>(
                new ProductMetadataRequest("P-1", "Babies", "Babyom")), Void.class);
        restTemplate.postForEntity(baseUrl("/internal/v1/products"), new HttpEntity<>(
                new ProductMetadataRequest("P-2", "Toys", "OtherBrand")), Void.class);

        restTemplate.postForEntity(baseUrl("/internal/v1/shelves"), new HttpEntity<>(
                new ShelfRequest("S-4000", List.of(
                        new ShelfItem("P-1", 10.0),
                        new ShelfItem("P-2", 20.0)
                ))), Void.class);

        ShopperProductsListResponse result = restTemplate.getForObject(
                baseUrl("/api/v1/shoppers/S-4000/products?category=Babies"), ShopperProductsListResponse.class);

        assertThat(result.products()).extracting(ShopperProductResponse::productId)
                .containsExactly("P-1");
    }

    @Test
    void limitAboveMaxIsRejected() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                baseUrl("/api/v1/shoppers/S-5000/products?limit=101"), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void unknownShopperReturnsEmptyListNotError() {
        ShopperProductsListResponse result = restTemplate.getForObject(
                baseUrl("/api/v1/shoppers/NOPE/products"), ShopperProductsListResponse.class);
        assertThat(result.products()).isEmpty();
    }
}