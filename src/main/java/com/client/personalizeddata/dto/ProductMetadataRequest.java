package com.client.personalizeddata.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Product metadata pushed by the internal data team, independent of shelf
 * feeds. May arrive before or after shelf entries referencing the same
 * productId (see V1__init_schema.sql for how out-of-order arrival is handled).
 */
public record ProductMetadataRequest(

        @NotBlank(message = "productId must not be blank")
        String productId,

        String category,

        String brand
) {
}