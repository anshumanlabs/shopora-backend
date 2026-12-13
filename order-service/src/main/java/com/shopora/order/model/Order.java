package com.shopora.order.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

  @Id private String id;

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
  private String orderStatus = OrderStatus.PENDING_PAYMENT.name();

  @Column(nullable = false)
  private String paymentStatus = "PENDING";

  @Column private String returnStatus;

  @Column(nullable = false)
  private LocalDateTime createdAt = LocalDateTime.now();

  @Column private LocalDateTime updatedAt;

  @Embedded private ShippingAddress shippingAddress;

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
    this.orderStatus = OrderStatus.PENDING_PAYMENT.name();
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

    if (OrderStatus.CANCELLED.name().equals(orderStatus)) {
      throw new IllegalStateException("A cancelled order cannot receive payment updates");
    }

    this.paymentStatus = status;
    this.orderStatus =
        "SUCCESS".equals(status)
            ? OrderStatus.PROCESSING.name()
            : OrderStatus.PAYMENT_FAILED.name();
    this.updatedAt = LocalDateTime.now();
  }

  public boolean advanceAutomatedStatus() {
    return OrderStatus.valueOf(orderStatus)
        .nextAutomatedStatus()
        .map(
            nextStatus -> {
              this.orderStatus = nextStatus.name();
              this.updatedAt = LocalDateTime.now();
              return true;
            })
        .orElse(false);
  }

  public boolean advanceAutomatedReturnStatus() {
    if (returnStatus == null) {
      return false;
    }

    return ReturnStatus.valueOf(returnStatus)
        .nextAutomatedStatus()
        .map(
            nextStatus -> {
              this.returnStatus = nextStatus.name();
              this.updatedAt = LocalDateTime.now();
              return true;
            })
        .orElse(false);
  }

  public void requestReturn() {
    if (!OrderStatus.DELIVERED.name().equals(orderStatus) || getReturnStatus() != null) {
      throw new IllegalStateException("A return can only be requested for a delivered order");
    }

    this.returnStatus = ReturnStatus.INITIATED.name();
    this.updatedAt = LocalDateTime.now();
  }

  public void decideReturn(boolean approved) {
    migrateLegacyReturnStatus();
    if (!ReturnStatus.INITIATED.name().equals(returnStatus)) {
      throw new IllegalStateException("A return decision requires a pending return request");
    }

    this.returnStatus = (approved ? ReturnStatus.APPROVED : ReturnStatus.REJECTED).name();
    this.updatedAt = LocalDateTime.now();
  }

  public boolean migrateLegacyReturnStatus() {
    ReturnStatus legacyStatus = legacyReturnStatus();
    if (legacyStatus == null) {
      return false;
    }

    this.orderStatus = OrderStatus.DELIVERED.name();
    this.returnStatus = legacyStatus.name();
    this.updatedAt = LocalDateTime.now();
    return true;
  }

  private ReturnStatus legacyReturnStatus() {
    if (returnStatus != null) {
      return null;
    }

    return switch (orderStatus) {
      case "RETURN_REQUESTED" -> ReturnStatus.INITIATED;
      case "RETURN_APPROVED" -> ReturnStatus.APPROVED;
      case "RETURN_REJECTED" -> ReturnStatus.REJECTED;
      case "RETURNED", "REFUND_INITIATED" -> ReturnStatus.RECEIVED;
      case "REFUNDED" -> ReturnStatus.REFUND_PROCESSED;
      default -> null;
    };
  }

  public void cancel() {
    if (!List.of(
            OrderStatus.PENDING_PAYMENT.name(),
            OrderStatus.PAYMENT_FAILED.name(),
            OrderStatus.PROCESSING.name(),
            OrderStatus.CONFIRMED.name())
        .contains(orderStatus)) {
      throw new IllegalStateException("Order cannot be cancelled at this stage");
    }
    this.orderStatus = OrderStatus.CANCELLED.name();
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
    return legacyReturnStatus() == null ? orderStatus : OrderStatus.DELIVERED.name();
  }

  public String getReturnStatus() {
    ReturnStatus legacyStatus = legacyReturnStatus();
    return returnStatus == null ? legacyStatus == null ? null : legacyStatus.name() : returnStatus;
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
