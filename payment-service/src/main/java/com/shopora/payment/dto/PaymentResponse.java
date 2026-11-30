package com.shopora.payment.dto;

import java.math.BigDecimal;

public record PaymentResponse(
    String paymentId,
    String orderId,
    String status,
    String provider,
    BigDecimal amount,
    String currency,
    String createdAt,
    String updatedAt,
    String message) {}