package com.shopora.order.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderResponse(
    String id,
    String userId,
    List<OrderItemResponse> items,
    ShippingAddressResponse shippingAddress,
    BigDecimal subtotal,
    BigDecimal discount,
    BigDecimal shipping,
    BigDecimal total,
    String orderStatus,
    String paymentStatus,
    String createdAt) {}