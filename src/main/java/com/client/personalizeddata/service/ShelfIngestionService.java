package com.client.personalizeddata.service;

import com.client.personalizeddata.dto.ShelfRequest;
import com.client.personalizeddata.repository.ShopperProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ingests a shopper's full personalized shelf from the internal data pipeline.
 * <p>
 * Semantics are <strong>full replace</strong>: the incoming payload becomes the
 * shopper's entire shelf. A delete-then-insert strategy is used inside a single
 * transaction so external readers always see a consistent state (MVCC snapshot).
 */
@Service
public class ShelfIngestionService {

    private final ShopperProductRepository shopperProductRepository;

    public ShelfIngestionService(ShopperProductRepository shopperProductRepository) {
        this.shopperProductRepository = shopperProductRepository;
    }

    /**
     * Replaces a shopper's entire shelf in one transaction.
     * <ul>
     *   <li>Deletes all existing entries for the shopper</li>
     *   <li>Bulk-inserts the new shelf via a single {@code unnest}-based statement</li>
     * </ul>
     * If the incoming shelf is empty, this effectively clears the shopper's shelf.
     */
    @Transactional
    public void replaceShelf(ShelfRequest request) {
        shopperProductRepository.deleteShelf(request.shopperId());
        shopperProductRepository.insertShelf(request.shopperId(), request.shelf());
    }
}