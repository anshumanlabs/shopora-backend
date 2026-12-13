package com.shopora.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OrderStatusScheduler {
  private static final Logger log = LoggerFactory.getLogger(OrderStatusScheduler.class);

  private final OrderLifecycleService lifecycleService;

  public OrderStatusScheduler(OrderLifecycleService lifecycleService) {
    this.lifecycleService = lifecycleService;
  }

  @Scheduled(fixedDelayString = "${app.order.tracking.poll-interval-ms:5000}")
  public void advanceStatuses() {
    int advancedCount = lifecycleService.advanceEligibleOrders();
    if (advancedCount > 0) {
      log.info("Order status scheduler advanced orderCount={}", advancedCount);
    }
  }
}
