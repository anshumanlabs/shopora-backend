package com.shopora.payment.service;

import com.shopora.payment.dto.PaymentRequest;
import com.shopora.payment.dto.PaymentResponse;
import com.shopora.payment.exception.PaymentNotFoundException;
import com.shopora.payment.model.Payment;
import com.shopora.payment.repository.PaymentRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentService {
  private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

  private final PaymentRepository paymentRepository;
  private final OrderPaymentClient orderPaymentClient;
  private final boolean mockAutoComplete;
  private final long mockCompletionDelaySeconds;

  public PaymentService(
      PaymentRepository paymentRepository,
      OrderPaymentClient orderPaymentClient,
      @Value("${app.payment.mock-auto-complete:false}") boolean mockAutoComplete,
      @Value("${app.payment.mock-completion-delay-seconds:3}") long mockCompletionDelaySeconds) {

    this.paymentRepository = paymentRepository;
    this.orderPaymentClient = orderPaymentClient;
    this.mockAutoComplete = mockAutoComplete;
    this.mockCompletionDelaySeconds = mockCompletionDelaySeconds;
    log.info(
        "PaymentService initialized mockAutoComplete={} delaySeconds={}",
        mockAutoComplete,
        mockCompletionDelaySeconds);
  }

  @Transactional
  public PaymentResponse createPayment(String userId, PaymentRequest request) {
    log.info(
        "createPayment called userId={} orderId={} provider={}",
        userId,
        request.orderId(),
        request.provider());

    if (userId == null || userId.isBlank()) {
      log.warn("createPayment rejected: missing authentication userId={}", userId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    // Idempotency: one payment record per order.
    var existing = paymentRepository.findByOrderIdAndUserId(request.orderId(), userId);
    if (existing.isPresent()) {
      log.info(
          "createPayment idempotent hit orderId={} userId={} existingPaymentId={}",
          request.orderId(),
          userId,
          existing.get().getId());
      return toResponse(existing.get());
    }

    // The amount comes from the order service, never from the browser.
    OrderPaymentClient.PaymentOrderDetails order =
        orderPaymentClient.getPaymentDetails(request.orderId(), userId);

    if (order == null || order.amount() == null || order.amount().signum() <= 0) {
      log.warn(
          "createPayment rejected: invalid amount orderId={} userId={}", request.orderId(), userId);
      throw new ResponseStatusException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Order has an invalid payment amount");
    }

    String provider =
        request.provider() == null || request.provider().isBlank()
            ? "MOCK_GATEWAY"
            : request.provider();

    if (!"MOCK_GATEWAY".equals(provider)) {
      log.warn(
          "createPayment rejected: unsupported provider={} orderId={}",
          provider,
          request.orderId());
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "This environment only supports MOCK_GATEWAY");
    }

    Payment payment = new Payment(request.orderId(), userId, order.amount(), "INR", provider);

    Payment saved = paymentRepository.save(payment);
    log.info(
        "Payment created paymentId={} orderId={} userId={} amount={} status={}",
        saved.getId(),
        saved.getOrderId(),
        saved.getUserId(),
        saved.getAmount(),
        saved.getStatus());
    return toResponse(saved);
  }

  @Transactional(readOnly = true)
  public PaymentResponse getPayment(String userId, String id) {
    log.debug("getPayment called paymentId={} userId={}", id, userId);

    Payment payment =
        paymentRepository
            .findByIdAndUserId(id, userId)
            .orElseThrow(
                () -> {
                  log.warn("getPayment not found paymentId={} userId={}", id, userId);
                  return new PaymentNotFoundException(id);
                });

    log.info(
        "getPayment retrieved paymentId={} userId={} status={}", id, userId, payment.getStatus());
    return toResponse(payment);
  }

  @Transactional(readOnly = true)
  public PaymentResponse getPaymentByOrder(String userId, String orderId) {
    log.debug("getPaymentByOrder called orderId={} userId={}", orderId, userId);

    Payment payment =
        paymentRepository
            .findByOrderIdAndUserId(orderId, userId)
            .orElseThrow(
                () -> {
                  log.warn("getPaymentByOrder not found orderId={} userId={}", orderId, userId);
                  return new PaymentNotFoundException("order:" + orderId);
                });

    log.info(
        "getPaymentByOrder retrieved paymentId={} orderId={} userId={} status={}",
        payment.getId(),
        orderId,
        userId,
        payment.getStatus());
    return toResponse(payment);
  }

  /**
   * Only the mock sandbox can auto-complete payments.
   *
   * <p>A production payment provider must call a verified webhook handler after signature
   * verification. Never mark a real payment successful on a timer.
   */
  @Scheduled(fixedDelayString = "${app.payment.poll-interval-ms:1000}")
  @Transactional
  public void processMockPayments() {
    if (!mockAutoComplete) {
      log.debug("processMockPayments skipped: mock auto-complete disabled");
      return;
    }

    log.info("processMockPayments running");
    LocalDateTime cutoff = LocalDateTime.now().minusSeconds(mockCompletionDelaySeconds);

    List<Payment> pending = paymentRepository.findByStatusAndCreatedAtBefore("PENDING", cutoff);

    for (Payment payment : pending) {
      payment.markSuccessful();
      paymentRepository.save(payment);
      log.info(
          "Payment auto-completed paymentId={} orderId={} status=SUCCESS",
          payment.getId(),
          payment.getOrderId());
    }

    // Retry notifications independently from the payment state transition.
    // If the order service is temporarily down, the successful payment remains
    // successful and its notification is retried on the next scheduled run.
    List<Payment> unnotified =
        paymentRepository.findByStatusInAndNotifiedAtIsNull(List.of("SUCCESS", "FAILED"));

    for (Payment payment : unnotified) {
      try {
        orderPaymentClient.notifyOrderService(payment.getOrderId(), payment.getStatus());

        payment.markNotified();
        paymentRepository.save(payment);
        log.info(
            "Payment notification sent paymentId={} orderId={} status={}",
            payment.getId(),
            payment.getOrderId(),
            payment.getStatus());
      } catch (RuntimeException exception) {
        log.error(
            "Payment notification failed paymentId={} orderId={} error={}",
            payment.getId(),
            payment.getOrderId(),
            exception.getMessage(),
            exception);
        // Keep notifiedAt null so the next scheduled run retries.
      }
    }
  }

  private PaymentResponse toResponse(Payment payment) {
    log.debug("toResponse converting paymentId={}", payment.getId());
    return new PaymentResponse(
        payment.getId(),
        payment.getOrderId(),
        payment.getStatus(),
        payment.getProvider(),
        payment.getAmount(),
        payment.getCurrency(),
        payment.getCreatedAt() == null ? null : payment.getCreatedAt().toString(),
        payment.getUpdatedAt() == null ? null : payment.getUpdatedAt().toString(),
        "Mock sandbox payment. Do not use real cards.");
  }
}
