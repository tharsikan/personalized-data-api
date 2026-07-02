package com.client.personalizeddata.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * A single (productId, relevancyScore) pair inside a shopper's shelf payload.
 */
public record ShelfItem(

        @NotBlank(message = "productId must not be blank")
        String productId,

        @NotNull(message = "relevancyScore is required")
        Double relevancyScore
) {
}