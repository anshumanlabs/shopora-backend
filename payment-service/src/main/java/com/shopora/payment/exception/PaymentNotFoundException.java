package com.shopora.payment.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class PaymentNotFoundException extends RuntimeException {
  public PaymentNotFoundException(String id) {
    super("Payment not found: " + id);
  }
}
