package com.shopora.payment.model;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "payments",
    uniqueConstraints = {
      @UniqueConstraint(name = "uk_payment_order_id", columnNames = "order_id")
    },
    indexes = {
      @Index(name = "idx_payment_status_created", columnList = "status, created_at"),
      @Index(name = "idx_payment_user", columnList = "user_id")
    })
public class Payment {
  private static final Logger log = LoggerFactory.getLogger(Payment.class);


  @Id
  private String id;

  @Column(name = "order_id", nullable = false, unique = true)
  private String orderId;

  @Column(name = "user_id", nullable = false)
  private String userId;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal amount;

  @Column(nullable = false, length = 3)
  private String currency = "INR";

  @Column(nullable = false)
  private String status = "PENDING";

  @Column(nullable = false)
  private String provider = "MOCK_GATEWAY";

  @Column(nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  private LocalDateTime updatedAt;

  private LocalDateTime notifiedAt;

  protected Payment() {}

  public Payment(
      String orderId,
      String userId,
      BigDecimal amount,
      String currency,
      String provider) {

    this.id = UUID.randomUUID().toString();
    this.orderId = orderId;
    this.userId = userId;
    this.amount = amount;
    this.currency = currency;
    this.provider = provider;
    this.status = "PENDING";
    this.createdAt = LocalDateTime.now();
  }

  public void markSuccessful() {
    if (!"PENDING".equals(status)) {
      return;
    }

    status = "SUCCESS";
    updatedAt = LocalDateTime.now();
  }

  public void markFailed() {
    if (!"PENDING".equals(status)) {
      return;
    }

    status = "FAILED";
    updatedAt = LocalDateTime.now();
  }

  public void markNotified() {
    notifiedAt = LocalDateTime.now();
  }

  public String getId() {
    return id;
  }

  public String getOrderId() {
    return orderId;
  }

  public String getUserId() {
    return userId;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public String getCurrency() {
    return currency;
  }

  public String getStatus() {
    return status;
  }

  public String getProvider() {
    return provider;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public LocalDateTime getNotifiedAt() {
    return notifiedAt;
  }
}