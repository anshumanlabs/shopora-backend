package com.shopora.order.api;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.shopora.order.dto.CreateOrderRequest;
import com.shopora.order.dto.OrderResponse;
import com.shopora.order.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
  private static final Logger log = LoggerFactory.getLogger(OrderController.class);


  private final OrderService orderService;

  public OrderController(OrderService orderService) {
    this.orderService = orderService;
    log.info("OrderController initialized");
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public OrderResponse create(
      @RequestHeader("X-User-Id") String authenticatedUserId,
      @Valid @RequestBody CreateOrderRequest request) {

    log.info("OrderController.create called user={} itemsCount={}",
        authenticatedUserId, request.items() == null ? 0 : request.items().size());
    return orderService.createOrder(authenticatedUserId, request);
  }

  @PostMapping("/from-cart")
  @ResponseStatus(HttpStatus.CREATED)
  public OrderResponse fromCart(
      @RequestHeader("X-User-Id") String authenticatedUserId,
      @Valid @RequestBody CreateOrderRequest request) {

    log.info("OrderController.fromCart called user={} itemsCount={}",
        authenticatedUserId, request.items() == null ? 0 : request.items().size());
    return orderService.createOrder(authenticatedUserId, request);
  }

  @GetMapping("/{id}")
  public OrderResponse get(
      @RequestHeader("X-User-Id") String authenticatedUserId,
      @PathVariable String id) {

    log.info("OrderController.get called orderId={} user={}", id, authenticatedUserId);
    return orderService.getOrder(authenticatedUserId, id);
  }

  @GetMapping
  public List<OrderResponse> list(
      @RequestHeader("X-User-Id") String authenticatedUserId) {

    log.info("OrderController.list called user={}", authenticatedUserId);
    return orderService.getOrdersByUser(authenticatedUserId);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void cancel(
      @RequestHeader("X-User-Id") String authenticatedUserId,
      @PathVariable String id) {

    log.info("OrderController.cancel called orderId={} user={}", id, authenticatedUserId);
    orderService.cancelOrder(authenticatedUserId, id);
  }
}