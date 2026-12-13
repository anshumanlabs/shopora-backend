package com.shopora.order.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class OrderLifecycleTest {

  @Test
  void successfulPaymentAdvancesThroughFulfillmentAndDemoRefundStatuses() {
    Order order = newOrder();

    order.applyPaymentResult("SUCCESS");
    assertEquals(OrderStatus.PROCESSING.name(), order.getOrderStatus());

    assertTrue(order.advanceAutomatedStatus());
    assertEquals(OrderStatus.PACKED.name(), order.getOrderStatus());
    assertTrue(order.advanceAutomatedStatus());
    assertEquals(OrderStatus.SHIPPED.name(), order.getOrderStatus());
    assertTrue(order.advanceAutomatedStatus());
    assertEquals(OrderStatus.OUT_FOR_DELIVERY.name(), order.getOrderStatus());
    assertTrue(order.advanceAutomatedStatus());
    assertEquals(OrderStatus.DELIVERED.name(), order.getOrderStatus());
    assertFalse(order.advanceAutomatedStatus());

    order.requestReturn();
    assertEquals(OrderStatus.DELIVERED.name(), order.getOrderStatus());
    assertEquals(ReturnStatus.INITIATED.name(), order.getReturnStatus());

    assertTrue(order.advanceAutomatedReturnStatus());
    assertEquals(ReturnStatus.APPROVED.name(), order.getReturnStatus());
    assertTrue(order.advanceAutomatedReturnStatus());
    assertEquals(ReturnStatus.PICKUP_SCHEDULED.name(), order.getReturnStatus());
    assertTrue(order.advanceAutomatedReturnStatus());
    assertEquals(ReturnStatus.PICKED_UP.name(), order.getReturnStatus());
    assertTrue(order.advanceAutomatedReturnStatus());
    assertEquals(ReturnStatus.RECEIVED.name(), order.getReturnStatus());
    assertTrue(order.advanceAutomatedReturnStatus());
    assertEquals(ReturnStatus.REFUND_PROCESSED.name(), order.getReturnStatus());
    assertFalse(order.advanceAutomatedReturnStatus());
    assertEquals(OrderStatus.DELIVERED.name(), order.getOrderStatus());
  }

  @Test
  void failedPaymentHasItsOwnStatusAndCanBeCancelled() {
    Order order = newOrder();

    order.applyPaymentResult("FAILED");
    assertEquals(OrderStatus.PAYMENT_FAILED.name(), order.getOrderStatus());

    order.cancel();
    assertEquals(OrderStatus.CANCELLED.name(), order.getOrderStatus());
  }

  @Test
  void returnCanOnlyBeRequestedAfterDeliveryAndCanBeRejected() {
    Order order = newOrder();

    assertThrows(IllegalStateException.class, order::requestReturn);

    order.applyPaymentResult("SUCCESS");
    for (int step = 0; step < 4; step++) {
      order.advanceAutomatedStatus();
    }

    order.requestReturn();
    order.decideReturn(false);
    assertEquals(OrderStatus.DELIVERED.name(), order.getOrderStatus());
    assertEquals(ReturnStatus.REJECTED.name(), order.getReturnStatus());
    assertFalse(order.advanceAutomatedReturnStatus());
  }

  private Order newOrder() {
    return new Order(
        "user-1",
        BigDecimal.TEN,
        BigDecimal.ZERO,
        BigDecimal.ZERO,
        BigDecimal.TEN,
        new ShippingAddress(
            "Test", "test@example.com", "9999999999", "Street", "City", "State", "123456"),
        List.of());
  }
}
