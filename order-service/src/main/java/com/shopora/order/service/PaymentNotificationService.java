package com.shopora.order.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shopora.order.dto.OrderResponse;

@Service
public class PaymentNotificationService {

  private final OrderService orderService;

  public PaymentNotificationService(OrderService orderService) {
    this.orderService = orderService;
  }

  @Transactional
  public OrderResponse handlePaymentResult(String orderId, String paymentStatus) {
    if (orderId == null || orderId.isBlank()) {
      throw new IllegalArgumentException("orderId is required");
    }

    if (paymentStatus == null
        || (!"SUCCESS".equals(paymentStatus) && !"FAILED".equals(paymentStatus))) {
      throw new IllegalArgumentException("Only SUCCESS or FAILED is supported");
    }

    return orderService.applyPaymentResult(orderId, paymentStatus);
  }
}