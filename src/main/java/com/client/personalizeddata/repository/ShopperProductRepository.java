package com.client.personalizeddata.repository;

import com.client.personalizeddata.dto.ShelfItem;
import com.client.personalizeddata.dto.ShopperProductResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ShopperProductRepository {

    private static final String DELETE_SHELF = """
            DELETE FROM shopper_products WHERE shopper_id = ?
            """;

    // Single set-based insert (via unnest) instead of N round trips or N
    // individual statements. category/brand are pulled from products in the
    // same statement so newly-arriving shelf data is denormalized immediately
    // when metadata already exists.
    private static final String INSERT_SHELF = """
            INSERT INTO shopper_products (shopper_id, product_id, relevancy_score, category, brand)
            SELECT ?, x.product_id, x.relevancy_score, p.category, p.brand
            FROM unnest(?::text[], ?::double precision[]) AS x(product_id, relevancy_score)
            LEFT JOIN products p ON p.product_id = x.product_id
            """;

    private final JdbcTemplate jdbcTemplate;

    public ShopperProductRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Deletes a shopper's current shelf. Intended to run in the same transaction as {@link #insertShelf}. */
    public void deleteShelf(String shopperId) {
        jdbcTemplate.update(DELETE_SHELF, shopperId);
    }

    /** Bulk-inserts a shopper's new shelf in one round trip. No-op for an empty list. */
    public void insertShelf(String shopperId, List<ShelfItem> shelf) {
        if (shelf.isEmpty()) {
            return;
        }

        String[] productIds = shelf.stream().map(ShelfItem::productId).toArray(String[]::new);
        Double[] scores = shelf.stream().map(ShelfItem::relevancyScore).toArray(Double[]::new);

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(INSERT_SHELF);
            Array productIdArray = connection.createArrayOf("text", productIds);
            Array scoreArray = connection.createArrayOf("float8", scores);
            ps.setString(1, shopperId);
            ps.setArray(2, productIdArray);
            ps.setArray(3, scoreArray);
            return ps;
        });
    }

    /**
     * Fast, filterable read for the external interface. Filters are applied
     * left-to-right against idx_shopper_products_read (shopper_id, category,
     * brand, relevancy_score DESC) so the planner can use an index-only scan
     * regardless of which optional filters are supplied.
     */
    public List<ShopperProductResponse> findByShopperId(String shopperId, String category, String brand, int limit) {
        StringBuilder sql = new StringBuilder("""
                SELECT product_id, relevancy_score, category, brand
                FROM shopper_products
                WHERE shopper_id = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(shopperId);

        if (category != null) {
            sql.append(" AND category = ?");
            params.add(category);
        }
        if (brand != null) {
            sql.append(" AND brand = ?");
            params.add(brand);
        }
        sql.append(" ORDER BY relevancy_score DESC LIMIT ?");
        params.add(limit);

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new ShopperProductResponse(
                rs.getString("product_id"),
                rs.getDouble("relevancy_score"),
                rs.getString("category"),
                rs.getString("brand")
        ), params.toArray());
    }
}