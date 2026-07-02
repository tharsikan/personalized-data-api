package com.client.personalizeddata.service;

import com.client.personalizeddata.dto.ProductMetadataRequest;
import com.client.personalizeddata.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductMetadataService {

    private final ProductRepository productRepository;

    public ProductMetadataService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public void upsert(ProductMetadataRequest request) {
        productRepository.upsertAndBackfill(request);
    }
}