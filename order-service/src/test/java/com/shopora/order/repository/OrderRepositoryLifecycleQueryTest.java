package com.shopora.order.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.shopora.order.model.Order;
import com.shopora.order.model.OrderItem;
import com.shopora.order.model.OrderStatus;
import com.shopora.order.model.ReturnStatus;
import com.shopora.order.model.ShippingAddress;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.order.tracking.auto-advance=false")
class OrderRepositoryLifecycleQueryTest {

  @Autowired private OrderRepository orderRepository;

  @Test
  void findsOrdersWhoseCurrentStatusIsEligibleForTimedProgression() {
    Order order =
        new Order(
            "user-1",
            BigDecimal.TEN,
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal.TEN,
            new ShippingAddress(
                "Test", "test@example.com", "9999999999", "Street", "City", "State", "123456"),
            List.<OrderItem>of());
    order.applyPaymentResult("SUCCESS");
    orderRepository.saveAndFlush(order);

    List<Order> eligible =
        orderRepository.findEligibleForStatusAdvance(
            OrderStatus.automatedStatuses(),
            ReturnStatus.automatedStatuses(),
            OrderStatus.legacyReturnStatuses(),
            LocalDateTime.now().plusSeconds(1));

    assertEquals(List.of(order.getId()), eligible.stream().map(Order::getId).toList());
  }
}
