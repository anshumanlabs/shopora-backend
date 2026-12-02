package com.shopora.payment.api;

import com.shopora.payment.dto.PaymentRequest;
import com.shopora.payment.dto.PaymentResponse;
import com.shopora.payment.service.PaymentService;
import jakarta.validation.Valid;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
  private static final Logger log = LoggerFactory.getLogger(PaymentController.class);


  private final PaymentService paymentService;

  public PaymentController(PaymentService paymentService) {
    this.paymentService = paymentService;
    log.info("PaymentController initialized");
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public PaymentResponse create(
      @RequestHeader("X-User-Id") String authenticatedUserId,
      @Valid @RequestBody PaymentRequest request) {

    log.info("PaymentController.create called user={} orderId={} provider={}",
        authenticatedUserId, request.orderId(), request.provider());
    return paymentService.createPayment(authenticatedUserId, request);
  }

  @GetMapping("/{id}")
  public PaymentResponse status(
      @RequestHeader("X-User-Id") String authenticatedUserId,
      @PathVariable String id) {

    log.info("PaymentController.status called paymentId={} user={}", id, authenticatedUserId);
    return paymentService.getPayment(authenticatedUserId, id);
  }

  @GetMapping
  public PaymentResponse byOrder(
      @RequestHeader("X-User-Id") String authenticatedUserId,
      @RequestParam String orderId) {

    log.info("PaymentController.byOrder called orderId={} user={}", orderId, authenticatedUserId);
    return paymentService.getPaymentByOrder(authenticatedUserId, orderId);
  }

  // There is intentionally no public PATCH endpoint for payment status.
}