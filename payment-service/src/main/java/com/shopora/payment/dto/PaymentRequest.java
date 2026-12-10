package com.shopora.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PaymentRequest(
    @Schema(
            description = "Order ID to pay for",
            example = "550e8400-e29b-41d4-a716-446655440000",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        String orderId,
    @Schema(
            description = "Payment method token from the frontend",
            example = "tok_visa_12345",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 512)
        String paymentMethodToken,
    @Schema(
            description = "Payment provider (only MOCK_GATEWAY supported)",
            example = "MOCK_GATEWAY")
        String provider) {}
