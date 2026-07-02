package com.client.personalizeddata.service;

import com.client.personalizeddata.dto.ShopperProductResponse;
import com.client.personalizeddata.dto.ShopperProductsListResponse;
import com.client.personalizeddata.repository.ShopperProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ShopperProductQueryService {

    public static final int DEFAULT_LIMIT = 10;
    public static final int MAX_LIMIT = 100;

    private final ShopperProductRepository shopperProductRepository;

    public ShopperProductQueryService(ShopperProductRepository shopperProductRepository) {
        this.shopperProductRepository = shopperProductRepository;
    }

    public ShopperProductsListResponse getProducts(String shopperId, String category, String brand, Integer limit) {
        int effectiveLimit = clampLimit(limit);

        List<ShopperProductResponse> products = shopperProductRepository.findByShopperId(
                shopperId,
                blankToNull(category),
                blankToNull(brand),
                effectiveLimit
        );

        return new ShopperProductsListResponse(shopperId, products);
    }

    private int clampLimit(Integer requested) {
        if (requested == null) {
            return DEFAULT_LIMIT;
        }
        if (requested < 1) {
            return 1;
        }
        return Math.min(requested, MAX_LIMIT);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}