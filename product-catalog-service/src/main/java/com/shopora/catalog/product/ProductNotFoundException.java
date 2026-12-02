package com.shopora.catalog.product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductNotFoundException extends RuntimeException {
  private static final Logger log = LoggerFactory.getLogger(ProductNotFoundException.class);

  public ProductNotFoundException(Long id) {
    super("Product not found: " + id);
  }
}
