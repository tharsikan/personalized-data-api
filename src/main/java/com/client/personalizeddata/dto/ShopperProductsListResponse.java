package com.client.personalizeddata.dto;

import java.util.List;

/**
 * Top-level response for GET /api/v1/shoppers/{shopperId}/products.
 */
public record ShopperProductsListResponse(
        String shopperId,
        List<ShopperProductResponse> products
) {
}