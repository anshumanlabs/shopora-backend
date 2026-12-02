package com.shopora.order.model;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "orders")
public class Order {
  private static final Logger log = LoggerFactory.getLogger(Order.class);


  @Id
  private String id;

  @Column(nullable = false)
  private String userId;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal subtotal = BigDecimal.ZERO;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal discount = BigDecimal.ZERO;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal shipping = BigDecimal.ZERO;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal total = BigDecimal.ZERO;

  @Column(nullable = false)
  private String orderStatus = "PENDING_PAYMENT";

  @Column(nullable = false)
  private String paymentStatus = "PENDING";

  @Column(nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  @Column
  private LocalDateTime updatedAt;

  @Embedded
  private ShippingAddress shippingAddress;

  @OneToMany(
      mappedBy = "order",
      cascade = CascadeType.ALL,
      orphanRemoval = true,
      fetch = FetchType.LAZY)
  private final List<OrderItem> items = new ArrayList<>();

  protected Order() {}

  public Order(
      String userId,
      BigDecimal subtotal,
      BigDecimal discount,
      BigDecimal shipping,
      BigDecimal total,
      ShippingAddress shippingAddress,
      List<OrderItem> items) {

    this.id = UUID.randomUUID().toString();
    this.userId = userId;
    this.subtotal = subtotal;
    this.discount = discount;
    this.shipping = shipping;
    this.total = total;
    this.orderStatus = "PENDING_PAYMENT";
    this.paymentStatus = "PENDING";
    this.createdAt = LocalDateTime.now();
    this.shippingAddress = shippingAddress;
    setItems(items);
  }

  public void setItems(List<OrderItem> items) {
    this.items.clear();

    if (items != null) {
      for (OrderItem item : items) {
        item.setOrder(this);
        this.items.add(item);
      }
    }
  }

  public void applyPaymentResult(String status) {
    if (!"SUCCESS".equals(status) && !"FAILED".equals(status)) {
      throw new IllegalArgumentException("Unsupported payment status: " + status);
    }

    if ("SUCCESS".equals(paymentStatus)) {
      if (!"SUCCESS".equals(status)) {
        throw new IllegalStateException("A successful payment cannot be downgraded");
      }
      return;
    }

    if ("CANCELLED".equals(orderStatus)) {
      throw new IllegalStateException("A cancelled order cannot receive payment updates");
    }

    this.paymentStatus = status;
    this.orderStatus = "SUCCESS".equals(status) ? "PROCESSING" : "PENDING_PAYMENT";
    this.updatedAt = LocalDateTime.now();
  }

  public void cancel() {
    if ("CANCELLED".equals(orderStatus)) {
      throw new IllegalStateException("Order is already cancelled");
    }
    if ("DELIVERED".equals(orderStatus)) {
      throw new IllegalStateException("A delivered order cannot be cancelled");
    }
    this.orderStatus = "CANCELLED";
    this.updatedAt = LocalDateTime.now();
  }

  public String getId() {
    return id;
  }

  public String getUserId() {
    return userId;
  }

  public BigDecimal getSubtotal() {
    return subtotal;
  }

  public BigDecimal getDiscount() {
    return discount;
  }

  public BigDecimal getShipping() {
    return shipping;
  }

  public BigDecimal getTotal() {
    return total;
  }

  public String getOrderStatus() {
    return orderStatus;
  }

  public String getPaymentStatus() {
    return paymentStatus;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public ShippingAddress getShippingAddress() {
    return shippingAddress;
  }

  public List<OrderItem> getItems() {
    return items;
  }
}