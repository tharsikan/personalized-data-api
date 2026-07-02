package com.client.personalizeddata.controller;

import com.client.personalizeddata.dto.ProductMetadataRequest;
import com.client.personalizeddata.dto.ShelfRequest;
import com.client.personalizeddata.service.ProductMetadataService;
import com.client.personalizeddata.service.ShelfIngestionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal interface: consumed by the data team's pipeline, not by eCommerce
 * servers. Not subject to the same latency requirements as the external
 * interface, but still transactional and validated.
 */
@RestController
@RequestMapping("/internal/v1")
public class InternalController {

    private final ShelfIngestionService shelfIngestionService;
    private final ProductMetadataService productMetadataService;

    public InternalController(ShelfIngestionService shelfIngestionService,
                               ProductMetadataService productMetadataService) {
        this.shelfIngestionService = shelfIngestionService;
        this.productMetadataService = productMetadataService;
    }

    /** Replaces a shopper's full personalized shelf. */
    @PostMapping("/shelves")
    public ResponseEntity<Void> putShelf(@Valid @RequestBody ShelfRequest request) {
        shelfIngestionService.replaceShelf(request);
        return ResponseEntity.accepted().build();
    }

    /** Upserts product metadata (category/brand). */
    @PostMapping("/products")
    public ResponseEntity<Void> putProductMetadata(@Valid @RequestBody ProductMetadataRequest request) {
        productMetadataService.upsert(request);
        return ResponseEntity.accepted().build();
    }
}