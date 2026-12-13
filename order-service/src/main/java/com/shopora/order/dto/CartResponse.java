package com.shopora.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Cart response")
public record CartResponse(
    @Schema(description = "User ID", example = "user-123") String userId,
    @Schema(description = "Cart items") List<CartItemResponse> items,
    @Schema(description = "Cart total", example = "2598.00") BigDecimal total) {}
