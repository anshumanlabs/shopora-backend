package com.shopora.order.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class OrderNotFoundException extends RuntimeException {
  private static final Logger log = LoggerFactory.getLogger(OrderNotFoundException.class);

  public OrderNotFoundException(String orderId) {
    super("Order not found: " + orderId);
    log.error("Error Occured for orderId: {}", orderId);
  }
}
