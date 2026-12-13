package com.shopora.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Order response")
public record OrderResponse(
    @Schema(description = "Order ID", example = "ORD-1001") String id,
    @Schema(description = "User ID", example = "user-123") String userId,
    @Schema(description = "Order items") List<OrderItemResponse> items,
    @Schema(description = "Shipping address") ShippingAddressResponse shippingAddress,
    @Schema(description = "Subtotal amount", example = "1999.00") BigDecimal subtotal,
    @Schema(description = "Discount amount", example = "100.00") BigDecimal discount,
    @Schema(description = "Shipping amount", example = "50.00") BigDecimal shipping,
    @Schema(description = "Total amount", example = "1949.00") BigDecimal total,
    @Schema(description = "Order status", example = "CONFIRMED") String orderStatus,
    @Schema(description = "Return lifecycle status", example = "PICKUP_SCHEDULED")
        String returnStatus,
    @Schema(description = "Payment status", example = "PAID") String paymentStatus,
    @Schema(description = "Created at", example = "2024-01-15T10:30:00") String createdAt) {}
