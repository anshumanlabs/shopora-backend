package com.shopora.payment.service;

import com.shopora.payment.dto.PaymentRequest;
import com.shopora.payment.dto.PaymentResponse;
import com.shopora.payment.exception.PaymentNotFoundException;
import com.shopora.payment.model.Payment;
import com.shopora.payment.repository.PaymentRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Service
public class PaymentService {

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
  }

  @Transactional
  public PaymentResponse createPayment(String userId, PaymentRequest request) {
    if (userId == null || userId.isBlank()) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    // Idempotency: one payment record per order.
    var existing = paymentRepository.findByOrderIdAndUserId(request.orderId(), userId);
    if (existing.isPresent()) {
      return toResponse(existing.get());
    }

    // The amount comes from the order service, never from the browser.
    OrderPaymentClient.PaymentOrderDetails order =
        orderPaymentClient.getPaymentDetails(request.orderId(), userId);

    if (order == null || order.amount() == null || order.amount().signum() <= 0) {
      throw new ResponseStatusException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          "Order has an invalid payment amount");
    }

    String provider =
        request.provider() == null || request.provider().isBlank()
            ? "MOCK_GATEWAY"
            : request.provider();

    if (!"MOCK_GATEWAY".equals(provider)) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "This environment only supports MOCK_GATEWAY");
    }

    Payment payment = new Payment(
        request.orderId(),
        userId,
        order.amount(),
        "INR",
        provider);

    return toResponse(paymentRepository.save(payment));
  }

  @Transactional(readOnly = true)
  public PaymentResponse getPayment(String userId, String id) {
    Payment payment = paymentRepository.findByIdAndUserId(id, userId)
        .orElseThrow(() -> new PaymentNotFoundException(id));

    return toResponse(payment);
  }

  @Transactional(readOnly = true)
  public PaymentResponse getPaymentByOrder(String userId, String orderId) {
    Payment payment = paymentRepository.findByOrderIdAndUserId(orderId, userId)
        .orElseThrow(() -> new PaymentNotFoundException("order:" + orderId));

    return toResponse(payment);
  }

  /**
   * Only the mock sandbox can auto-complete payments.
   *
   * A production payment provider must call a verified webhook handler after
   * signature verification. Never mark a real payment successful on a timer.
   */
  @Scheduled(fixedDelayString = "${app.payment.poll-interval-ms:1000}")
  @Transactional
  public void processMockPayments() {
    if (!mockAutoComplete) {
      return;
    }

    LocalDateTime cutoff =
        LocalDateTime.now().minusSeconds(mockCompletionDelaySeconds);

    List<Payment> pending =
        paymentRepository.findByStatusAndCreatedAtBefore("PENDING", cutoff);

    for (Payment payment : pending) {
      payment.markSuccessful();
      paymentRepository.save(payment);
    }

    // Retry notifications independently from the payment state transition.
    // If the order service is temporarily down, the successful payment remains
    // successful and its notification is retried on the next scheduled run.
    List<Payment> unnotified =
        paymentRepository.findByStatusInAndNotifiedAtIsNull(
            List.of("SUCCESS", "FAILED"));

    for (Payment payment : unnotified) {
      try {
        orderPaymentClient.notifyOrderService(
            payment.getOrderId(),
            payment.getStatus());

        payment.markNotified();
        paymentRepository.save(payment);
      } catch (RuntimeException exception) {
        // Keep notifiedAt null so the next scheduled run retries.
      }
    }
  }

  private PaymentResponse toResponse(Payment payment) {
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