package com.client.personalizeddata.dto;

/**
 * A single product as returned to the eCommerce (external) caller.
 */
public record ShopperProductResponse(
        String productId,
        Double relevancyScore,
        String category,
        String brand
) {
}