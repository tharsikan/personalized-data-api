package com.client.personalizeddata.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Payload from the internal data team representing the full, current shelf
 * for a shopper. Semantics are "replace" - see ShelfIngestionService for the
 * delete-then-insert strategy and why it was chosen over a diffing upsert.
 */
public record ShelfRequest(

        @NotBlank(message = "shopperId must not be blank")
        String shopperId,

        @NotNull(message = "shelf must not be null (send an empty array to clear a shelf)")
        @Size(max = 1000, message = "shelf must not exceed 1000 items per request")
        @Valid
        List<ShelfItem> shelf
) {
}