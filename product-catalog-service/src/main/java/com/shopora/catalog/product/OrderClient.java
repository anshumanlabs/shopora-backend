package com.shopora.catalog.product;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class OrderClient {
  private static final Logger log = LoggerFactory.getLogger(OrderClient.class);

  private final RestClient restClient;
  private final String internalSecret;

  public OrderClient(
      @Value("${app.order-service.base-url}") String orderServiceUrl,
      @Value("${app.internal.shared-secret}") String internalSecret) {

    this.restClient = RestClient.create(orderServiceUrl);
    this.internalSecret = internalSecret;
  }

  public boolean hasPurchased(String userId, String productId) {
    log.debug("OrderClient.hasPurchased called userId={} productId={}", userId, productId);
    Boolean result =
        restClient
            .get()
            .uri(
                uriBuilder ->
                    uriBuilder
                        .path("/internal/payments/orders/purchased")
                        .queryParam("userId", userId)
                        .queryParam("productId", productId)
                        .build())
            .header("X-Internal-Secret", internalSecret)
            .retrieve()
            .body(Boolean.class);
    boolean purchased = Boolean.TRUE.equals(result);
    log.info(
        "OrderClient.hasPurchased completed userId={} productId={} purchased={}",
        userId,
        productId,
        purchased);
    return purchased;
  }
}
