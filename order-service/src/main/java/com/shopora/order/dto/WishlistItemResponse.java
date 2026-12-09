package com.shopora.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record WishlistItemResponse(
    @JsonProperty("productId") Long productId,
    @JsonProperty("addedAt") String addedAt
) {}