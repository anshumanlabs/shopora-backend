package com.shopora.order.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProductCatalogClient {

  private final RestClient restClient;

  public ProductCatalogClient(
      RestClient.Builder builder,
      @Value("${app.product-service.base-url}") String productServiceUrl) {

    this.restClient = builder.baseUrl(productServiceUrl).build();
  }

  public ProductPricingResponse getProduct(String productId) {
    return restClient.get()
        .uri("/api/products/{id}", productId)
        .retrieve()
        .body(ProductPricingResponse.class);
  }

  public void restoreStock(Long productId, int quantity) {
    restClient.post()
        .uri("/api/products/{id}/restore?quantity={quantity}", productId, quantity)
        .retrieve()
        .toBodilessEntity();
  }

  public void reserveStock(Long productId, int quantity) {
    restClient.post()
        .uri("/api/products/{id}/reserve?quantity={quantity}", productId, quantity)
        .retrieve()
        .toBodilessEntity();
  }
}