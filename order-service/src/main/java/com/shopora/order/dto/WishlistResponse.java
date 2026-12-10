package com.shopora.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Wishlist response")
public record WishlistResponse(
    @Schema(description = "User ID", example = "user-123") @JsonProperty("userId") String userId,
    @Schema(description = "Wishlist items") @JsonProperty("items") List<WishlistItemResponse> items,
    @Schema(description = "Total item count", example = "3") @JsonProperty("totalCount")
        int totalCount) {}
