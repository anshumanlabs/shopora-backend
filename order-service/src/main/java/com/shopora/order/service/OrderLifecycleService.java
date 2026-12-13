package com.shopora.order.service;

import com.shopora.order.model.Order;
import com.shopora.order.model.OrderStatus;
import com.shopora.order.model.ReturnStatus;
import com.shopora.order.repository.OrderRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderLifecycleService {
  private static final Logger log = LoggerFactory.getLogger(OrderLifecycleService.class);

  private final OrderRepository orderRepository;
  private final boolean autoAdvanceEnabled;
  private final long stepDelayMs;

  public OrderLifecycleService(
      OrderRepository orderRepository,
      @Value("${app.order.tracking.auto-advance:true}") boolean autoAdvanceEnabled,
      @Value("${app.order.tracking.step-delay-ms:120000}") long stepDelayMs) {
    if (stepDelayMs <= 0) {
      throw new IllegalArgumentException("Order tracking step delay must be positive");
    }

    this.orderRepository = orderRepository;
    this.autoAdvanceEnabled = autoAdvanceEnabled;
    this.stepDelayMs = stepDelayMs;
  }

  @Transactional
  public int advanceEligibleOrders() {
    if (!autoAdvanceEnabled) {
      return 0;
    }

    LocalDateTime cutoff = LocalDateTime.now().minus(Duration.ofMillis(stepDelayMs));
    List<Order> eligibleOrders =
        orderRepository.findEligibleForStatusAdvance(
            OrderStatus.automatedStatuses(),
            ReturnStatus.automatedStatuses(),
            OrderStatus.legacyReturnStatuses(),
            cutoff);

    int advancedCount = 0;
    for (Order order : eligibleOrders) {
      String previousStatus = order.getOrderStatus();
      String previousReturnStatus = order.getReturnStatus();
      boolean migratedLegacyStatus = order.migrateLegacyReturnStatus();
      boolean advanced =
          migratedLegacyStatus
              || (order.getReturnStatus() == null
                  ? order.advanceAutomatedStatus()
                  : order.advanceAutomatedReturnStatus());
      if (advanced) {
        advancedCount++;
        log.info(
            "Order lifecycle advanced orderId={} previousStatus={} newStatus={} previousReturnStatus={} newReturnStatus={}",
            order.getId(),
            previousStatus,
            order.getOrderStatus(),
            previousReturnStatus,
            order.getReturnStatus());
      }
    }

    return advancedCount;
  }
}
