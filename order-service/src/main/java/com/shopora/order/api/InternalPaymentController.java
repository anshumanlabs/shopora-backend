package com.shopora.order.api;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.shopora.order.dto.OrderResponse;
import com.shopora.order.model.Order;
import com.shopora.order.repository.OrderRepository;
import com.shopora.order.service.PaymentNotificationService;

@RestController
@RequestMapping("/internal")
public class InternalPaymentController {
  private static final Logger log = LoggerFactory.getLogger(InternalPaymentController.class);


  private final PaymentNotificationService notificationService;
  private final OrderRepository orderRepository;
  private final String internalSecret;

  public InternalPaymentController(
      PaymentNotificationService notificationService,
      OrderRepository orderRepository,
      @Value("${app.internal.shared-secret}") String internalSecret) {

    this.notificationService = notificationService;
    this.orderRepository = orderRepository;
    this.internalSecret = internalSecret;
    log.info("InternalPaymentController initialized");
  }

  @GetMapping("/orders/{orderId}/payment-details")
  public PaymentOrderDetails getPaymentDetails(
      @PathVariable String orderId,
      @RequestHeader("X-Internal-Secret") String suppliedSecret,
      @RequestParam String userId) {

    log.debug("InternalPaymentController.getPaymentDetails called orderId={} userId={}",
        orderId, userId);

    if (!constantTimeEquals(internalSecret, suppliedSecret)) {
      log.warn("InternalPaymentController.getPaymentDetails rejected: invalid secret orderId={} userId={}",
          orderId, userId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal credential");
    }

    Order order = orderRepository.findById(orderId)
        .orElseThrow(() -> {
          log.warn("InternalPaymentController.getPaymentDetails not found orderId={}", orderId);
          return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
        });

    if (!order.getUserId().equals(userId)) {
      log.warn("InternalPaymentController.getPaymentDetails rejected: order ownership mismatch orderId={} userId={} owner={}",
          orderId, userId, order.getUserId());
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order does not belong to user");
    }

    log.info("InternalPaymentController.getPaymentDetails returned orderId={} amount={}",
        orderId, order.getTotal());
    return new PaymentOrderDetails(order.getId(), order.getTotal());
  }

  @PostMapping("/payments/{orderId}/result")
  public OrderResponse paymentResult(
      @PathVariable String orderId,
      @RequestHeader("X-Internal-Secret") String suppliedSecret,
      @RequestParam String status) {

    log.info("InternalPaymentController.paymentResult called orderId={} status={}",
        orderId, status);

    if (!constantTimeEquals(internalSecret, suppliedSecret)) {
      log.warn("InternalPaymentController.paymentResult rejected: invalid secret orderId={}", orderId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal credential");
    }

    log.debug("InternalPaymentController.paymentResult delegating to notificationService orderId={}", orderId);
    return notificationService.handlePaymentResult(orderId, status);
  }

  @GetMapping("/payments/orders/purchased")
  public boolean isPurchased(
      @RequestHeader("X-Internal-Secret") String suppliedSecret,
      @RequestParam String userId,
      @RequestParam String productId) {

    log.debug("InternalPaymentController.isPurchased called userId={} productId={}",
        userId, productId);

    if (!constantTimeEquals(internalSecret, suppliedSecret)) {
      log.warn("InternalPaymentController.isPurchased rejected: invalid secret userId={}", userId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal credential");
    }

    boolean purchased = orderRepository.countPurchasedOrders(userId, productId) > 0;
    log.info("InternalPaymentController.isPurchased userId={} productId={} purchased={}",
        userId, productId, purchased);
    return purchased;
  }

  private boolean constantTimeEquals(String expected, String supplied) {
    if (expected == null || supplied == null || expected.isBlank()) {
      return false;
    }

    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.UTF_8),
        supplied.getBytes(StandardCharsets.UTF_8));
  }

  public record PaymentOrderDetails(String orderId, BigDecimal amount) {}
}