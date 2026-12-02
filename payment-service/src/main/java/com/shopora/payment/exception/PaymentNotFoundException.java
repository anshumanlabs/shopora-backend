package com.shopora.payment.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class PaymentNotFoundException extends RuntimeException {
  private static final Logger log = LoggerFactory.getLogger(PaymentNotFoundException.class);

  public PaymentNotFoundException(String id) {
    super("Payment not found: " + id);
  }
}
