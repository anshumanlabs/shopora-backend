package com.shopora.payment.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
  @ExceptionHandler(PaymentNotFoundException.class)
  public ResponseEntity<Map<String, Object>> handleNotFound(PaymentNotFoundException ex) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", ex.getMessage());
    body.put("status", 404);
    body.put("timestamp", Instant.now().toString());
    return ResponseEntity.status(404).body(body);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", ex.getMessage());
    body.put("status", 500);
    body.put("timestamp", Instant.now().toString());
    return ResponseEntity.status(500).body(body);
  }
}
