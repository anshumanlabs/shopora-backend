package com.shopora.order.service;

import java.math.BigDecimal;

public record ProductPricingResponse(
    Long id,
    String name,
    String image,
    BigDecimal price,
    int stock,
    boolean active) {}