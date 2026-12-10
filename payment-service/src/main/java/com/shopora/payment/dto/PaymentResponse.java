package com.shopora.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

public record PaymentResponse(
    @Schema(description = "Payment ID", example = "550e8400-e29b-41d4-a716-446655440000")
        String paymentId,
    @Schema(description = "Associated order ID", example = "550e8400-e29b-41d4-a716-446655440000")
        String orderId,
    @Schema(description = "Payment status", example = "SUCCESS") String status,
    @Schema(description = "Payment provider", example = "MOCK_GATEWAY") String provider,
    @Schema(description = "Payment amount", example = "1499.00") BigDecimal amount,
    @Schema(description = "Currency code", example = "INR") String currency,
    @Schema(description = "Creation timestamp (ISO-8601)", example = "2026-11-15T10:30:00")
        String createdAt,
    @Schema(description = "Last update timestamp (ISO-8601)", example = "2026-11-15T10:33:00")
        String updatedAt,
    @Schema(description = "Informational message") String message) {}
