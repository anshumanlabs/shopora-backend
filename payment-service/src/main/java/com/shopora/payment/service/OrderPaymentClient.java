package com.shopora.payment.service;

import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OrderPaymentClient {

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
    return restClient.get()
        .uri(uriBuilder -> uriBuilder
            .path("/internal/orders/{orderId}/payment-details")
            .queryParam("userId", userId)
            .build(orderId))
        .header("X-Internal-Secret", internalSecret)
        .retrieve()
        .body(PaymentOrderDetails.class);
  }

  public void notifyOrderService(String orderId, String status) {
    restClient.post()
        .uri(uriBuilder -> uriBuilder
            .path("/internal/payments/{orderId}/result")
            .queryParam("status", status)
            .build(orderId))
        .header("X-Internal-Secret", internalSecret)
        .retrieve()
        .toBodilessEntity();
  }

  public record PaymentOrderDetails(String orderId, BigDecimal amount) {}
}