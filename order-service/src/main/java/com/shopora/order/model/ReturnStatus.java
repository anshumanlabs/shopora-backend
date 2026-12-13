package com.shopora.order.model;

import java.util.List;
import java.util.Optional;

public enum ReturnStatus {
  INITIATED,
  APPROVED,
  PICKUP_SCHEDULED,
  PICKED_UP,
  RECEIVED,
  REFUND_PROCESSED,
  REJECTED;

  public Optional<ReturnStatus> nextAutomatedStatus() {
    return switch (this) {
      case INITIATED -> Optional.of(APPROVED);
      case APPROVED -> Optional.of(PICKUP_SCHEDULED);
      case PICKUP_SCHEDULED -> Optional.of(PICKED_UP);
      case PICKED_UP -> Optional.of(RECEIVED);
      case RECEIVED -> Optional.of(REFUND_PROCESSED);
      default -> Optional.empty();
    };
  }

  public static List<String> automatedStatuses() {
    return List.of(
        INITIATED.name(),
        APPROVED.name(),
        PICKUP_SCHEDULED.name(),
        PICKED_UP.name(),
        RECEIVED.name());
  }
}
