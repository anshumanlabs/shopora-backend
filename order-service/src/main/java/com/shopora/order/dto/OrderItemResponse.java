package com.shopora.order.dto;

import java.math.BigDecimal;

public record OrderItemResponse(
    String productId,
    String name,
    String image,
    BigDecimal price,
    int quantity) {}