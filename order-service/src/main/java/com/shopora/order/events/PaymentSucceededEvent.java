package com.shopora.order.events;

import java.time.Instant;

public record PaymentSucceededEvent(
    String orderId, String paymentId, String customerId, Instant occurredAt) {}
