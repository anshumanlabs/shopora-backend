package com.shopora.order.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {
  @ExceptionHandler(OrderNotFoundException.class)
  public ResponseEntity<Map<String, Object>> handleNotFound(OrderNotFoundException ex) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", ex.getMessage());
    body.put("status", 404);
    body.put("timestamp", java.time.Instant.now().toString());
    return ResponseEntity.status(404).body(body);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<Map<String, Object>> handleTypeMismatch(
      MethodArgumentTypeMismatchException ex) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", "Invalid request parameter: " + ex.getName());
    body.put("status", 400);
    body.put("timestamp", java.time.Instant.now().toString());
    return ResponseEntity.status(400).body(body);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("error", ex.getMessage());
    body.put("status", 500);
    body.put("timestamp", java.time.Instant.now().toString());
    return ResponseEntity.status(500).body(body);
  }
}
