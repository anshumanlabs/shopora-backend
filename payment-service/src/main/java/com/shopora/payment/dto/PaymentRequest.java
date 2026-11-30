package com.shopora.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PaymentRequest(
        @NotBlank String orderId,
        @NotBlank @Size(max = 512) String paymentMethodToken,
        String provider) {
}