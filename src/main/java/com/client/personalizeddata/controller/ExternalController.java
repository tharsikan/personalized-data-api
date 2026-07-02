package com.client.personalizeddata.controller;

import com.client.personalizeddata.dto.ShopperProductsListResponse;
import com.client.personalizeddata.service.ShopperProductQueryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * External interface: consumed by eCommerce servers in real time. Every
 * request is served by a single indexed query - see
 * ShopperProductRepository#findByShopperId and
 * V1__init_schema.sql#idx_shopper_products_read.
 */
@RestController
@RequestMapping("/api/v1")
@Validated
public class ExternalController {

    private final ShopperProductQueryService queryService;

    public ExternalController(ShopperProductQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/shoppers/{shopperId}/products")
    public ShopperProductsListResponse getProductsByShopper(
            @PathVariable String shopperId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false)
            @Min(value = 1, message = "limit must be at least 1")
            @Max(value = 100, message = "limit must not exceed 100")
            Integer limit
    ) {
        return queryService.getProducts(shopperId, category, brand, limit);
    }
}