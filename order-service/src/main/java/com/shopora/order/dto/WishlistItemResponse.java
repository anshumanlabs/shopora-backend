package com.shopora.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Wishlist item response")
public record WishlistItemResponse(
    @Schema(description = "Product ID", example = "550e8400-e29b-41d4-a716-446655440000")
        @JsonProperty("productId")
        Long productId,
    @Schema(description = "Added at timestamp", example = "2024-01-15T10:30:00")
        @JsonProperty("addedAt")
        String addedAt) {}
