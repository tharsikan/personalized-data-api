package com.client.personalizeddata.repository;

import com.client.personalizeddata.dto.ProductMetadataRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProductRepository {

    private static final String UPSERT_PRODUCT = """
            INSERT INTO products (product_id, category, brand, updated_at)
            VALUES (?, ?, ?, now())
            ON CONFLICT (product_id)
            DO UPDATE SET category = EXCLUDED.category,
                          brand = EXCLUDED.brand,
                          updated_at = now()
            """;

    // Backfill: any shopper_products row already referencing this product needs
    // its denormalized category/brand refreshed to match. This is the price we
    // pay at write time for a join-free read path.
    private static final String BACKFILL_SHOPPER_PRODUCTS = """
            UPDATE shopper_products
            SET category = ?, brand = ?, updated_at = now()
            WHERE product_id = ?
              AND (category IS DISTINCT FROM ? OR brand IS DISTINCT FROM ?)
            """;

    private final JdbcTemplate jdbcTemplate;

    public ProductRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Upserts product metadata and backfills any shelf entries that were
     * ingested before this metadata arrived. Runs in the caller's transaction.
     */
    public void upsertAndBackfill(ProductMetadataRequest request) {
        jdbcTemplate.update(UPSERT_PRODUCT,
                request.productId(), request.category(), request.brand());

        jdbcTemplate.update(BACKFILL_SHOPPER_PRODUCTS,
                request.category(), request.brand(), request.productId(),
                request.category(), request.brand());
    }
}