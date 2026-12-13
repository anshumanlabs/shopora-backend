package com.shopora.order.model;

import java.util.List;
import java.util.Optional;

public enum OrderStatus {
  PENDING_PAYMENT,
  PAYMENT_FAILED,
  CONFIRMED,
  PROCESSING,
  PACKED,
  SHIPPED,
  OUT_FOR_DELIVERY,
  DELIVERED,
  CANCELLED;

  public Optional<OrderStatus> nextAutomatedStatus() {
    return switch (this) {
      case CONFIRMED -> Optional.of(PROCESSING);
      case PROCESSING -> Optional.of(PACKED);
      case PACKED -> Optional.of(SHIPPED);
      case SHIPPED -> Optional.of(OUT_FOR_DELIVERY);
      case OUT_FOR_DELIVERY -> Optional.of(DELIVERED);
      default -> Optional.empty();
    };
  }

  public static List<String> automatedStatuses() {
    return List.of(
        CONFIRMED.name(),
        PROCESSING.name(),
        PACKED.name(),
        SHIPPED.name(),
        OUT_FOR_DELIVERY.name());
  }

  public static List<String> legacyReturnStatuses() {
    return List.of(
        "RETURN_REQUESTED",
        "RETURN_APPROVED",
        "RETURN_REJECTED",
        "RETURNED",
        "REFUND_INITIATED",
        "REFUNDED");
  }
}
