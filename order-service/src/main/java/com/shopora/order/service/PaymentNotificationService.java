package com.shopora.order.service;

import com.shopora.order.dto.OrderResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentNotificationService {
  private static final Logger log = LoggerFactory.getLogger(PaymentNotificationService.class);

  private final OrderService orderService;

  public PaymentNotificationService(OrderService orderService) {
    this.orderService = orderService;
  }

  @Transactional
  public OrderResponse handlePaymentResult(String orderId, String paymentStatus) {
    log.info("handlePaymentResult called orderId={} paymentStatus={}", orderId, paymentStatus);

    if (orderId == null || orderId.isBlank()) {
      log.warn("handlePaymentResult rejected: missing orderId");
      throw new IllegalArgumentException("orderId is required");
    }

    if (paymentStatus == null
        || (!"SUCCESS".equals(paymentStatus) && !"FAILED".equals(paymentStatus))) {
      log.warn(
          "handlePaymentResult rejected: invalid paymentStatus={} orderId={}",
          paymentStatus,
          orderId);
      throw new IllegalArgumentException("Only SUCCESS or FAILED is supported");
    }

    log.debug("handlePaymentResult delegating to OrderService orderId={}", orderId);
    return orderService.applyPaymentResult(orderId, paymentStatus);
  }
}
