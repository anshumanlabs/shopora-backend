package com.shopora.order.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record WishlistResponse(
    @JsonProperty("userId") String userId,
    @JsonProperty("items") List<WishlistItemResponse> items,
    @JsonProperty("totalCount") int totalCount
) {}