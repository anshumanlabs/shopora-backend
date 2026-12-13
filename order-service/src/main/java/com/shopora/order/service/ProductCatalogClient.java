package com.shopora.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProductCatalogClient {
  private static final Logger log = LoggerFactory.getLogger(ProductCatalogClient.class);

  private final RestClient restClient;

  public ProductCatalogClient(
      RestClient.Builder builder,
      @Value("${app.product-service.base-url}") String productServiceUrl) {

    this.restClient = builder.baseUrl(productServiceUrl).build();
  }

  public ProductPricingResponse getProduct(String productId) {
    log.debug("getProduct called productId={}", productId);
    ProductPricingResponse product =
        restClient
            .get()
            .uri("/api/products/{id}", productId)
            .retrieve()
            .body(ProductPricingResponse.class);
    if (product == null) {
      log.warn("getProduct returned null productId={}", productId);
    } else {
      log.debug("getProduct found productId={} active={}", productId, product.active());
    }
    return product;
  }

  public void restoreStock(Long productId, int quantity) {
    log.debug("restoreStock called productId={} quantity={}", productId, quantity);
    restClient
        .post()
        .uri("/api/products/{id}/restore?quantity={quantity}", productId, quantity)
        .retrieve()
        .toBodilessEntity();
    log.info("Stock restored productId={} quantity={}", productId, quantity);
  }

  public void reserveStock(Long productId, int quantity) {
    log.debug("reserveStock called productId={} quantity={}", productId, quantity);
    restClient
        .post()
        .uri("/api/products/{id}/reserve?quantity={quantity}", productId, quantity)
        .retrieve()
        .toBodilessEntity();
    log.info("Stock reserved productId={} quantity={}", productId, quantity);
  }
}
