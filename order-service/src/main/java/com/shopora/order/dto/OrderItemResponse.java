package com.shopora.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Order item response")
public record OrderItemResponse(
    @Schema(description = "Product ID", example = "550e8400-e29b-41d4-a716-446655440000")
        String productId,
    @Schema(description = "Product name", example = "Wireless Mouse") String name,
    @Schema(description = "Product image URL", example = "https://cdn.example.com/mouse.jpg")
        String image,
    @Schema(description = "Unit price", example = "1299.00") BigDecimal price,
    @Schema(description = "Quantity", example = "2") int quantity) {}
