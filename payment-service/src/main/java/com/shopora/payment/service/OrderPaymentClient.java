package com.shopora.payment.service;

import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OrderPaymentClient {
  private static final Logger log = LoggerFactory.getLogger(OrderPaymentClient.class);

  private final RestClient restClient;
  private final String internalSecret;

  public OrderPaymentClient(
      RestClient.Builder builder,
      @Value("${app.order-service.base-url}") String orderServiceUrl,
      @Value("${app.internal.shared-secret}") String internalSecret) {

    this.restClient = builder.baseUrl(orderServiceUrl).build();
    this.internalSecret = internalSecret;
  }

  public PaymentOrderDetails getPaymentDetails(String orderId, String userId) {
    log.debug("getPaymentDetails called orderId={} userId={}", orderId, userId);
    PaymentOrderDetails details =
        restClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path("/internal/orders/{orderId}/payment-details")
                        .queryParam("userId", userId)
                        .build(orderId))
            .header("X-Internal-Secret", internalSecret)
            .retrieve()
            .body(PaymentOrderDetails.class);
    if (details == null) {
      log.warn("getPaymentDetails returned null orderId={} userId={}", orderId, userId);
    } else {
      log.debug("getPaymentDetails found orderId={} amount={}", orderId, details.amount());
    }
    return details;
  }

  public void notifyOrderService(String orderId, String status) {
    log.info("notifyOrderService called orderId={} status={}", orderId, status);
    restClient
        .post()
        .uri(
            uriBuilder ->
                uriBuilder
                    .path("/internal/payments/{orderId}/result")
                    .queryParam("status", status)
                    .build(orderId))
        .header("X-Internal-Secret", internalSecret)
        .retrieve()
        .toBodilessEntity();
    log.debug("notifyOrderService completed orderId={} status={}", orderId, status);
  }

  public record PaymentOrderDetails(String orderId, BigDecimal amount) {}
}
