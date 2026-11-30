package com.shopora.order.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import com.shopora.order.dto.CreateOrderRequest;
import com.shopora.order.dto.OrderItemResponse;
import com.shopora.order.dto.OrderResponse;
import com.shopora.order.dto.ShippingAddressResponse;
import com.shopora.order.exception.OrderNotFoundException;
import com.shopora.order.model.Order;
import com.shopora.order.model.OrderItem;
import com.shopora.order.model.ShippingAddress;
import com.shopora.order.repository.OrderRepository;

@Service
public class OrderService {

  private final OrderRepository orderRepository;
  private final ProductCatalogClient productCatalogClient;

  public OrderService(
      OrderRepository orderRepository,
      ProductCatalogClient productCatalogClient) {

    this.orderRepository = orderRepository;
    this.productCatalogClient = productCatalogClient;
  }

  @Transactional
  public OrderResponse createOrder(
      String authenticatedUserId,
      CreateOrderRequest request) {

    if (authenticatedUserId == null || authenticatedUserId.isBlank()) {
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Authentication is required");
    }

    ShippingAddress address = new ShippingAddress(
        request.shippingAddress().fullName(),
        request.shippingAddress().email(),
        request.shippingAddress().phone(),
        request.shippingAddress().address(),
        request.shippingAddress().city(),
        request.shippingAddress().state(),
        request.shippingAddress().pincode());

    List<OrderItem> orderItems = new ArrayList<>();
    BigDecimal subtotal = BigDecimal.ZERO;

    for (CreateOrderRequest.CreateOrderItem requestedItem : request.items()) {
      ProductPricingResponse product = fetchProduct(requestedItem.productId());

      if (product == null || !product.active()) {
        throw new ResponseStatusException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Product is unavailable: " + requestedItem.productId());
      }

      if (product.stock() < requestedItem.quantity()) {
        throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "Insufficient stock for product: " + requestedItem.productId());
      }

      BigDecimal price =
          product.price().setScale(2, RoundingMode.HALF_UP);

      subtotal = subtotal.add(
          price.multiply(BigDecimal.valueOf(requestedItem.quantity())));

      orderItems.add(new OrderItem(
          String.valueOf(product.id()),
          product.name(),
          product.image(),
          price,
          requestedItem.quantity()));
    }

    subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);

    // Centralized demo pricing policy. The browser does not set these values.
    BigDecimal discount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    BigDecimal shipping =
        subtotal.compareTo(new BigDecimal("999.00")) >= 0
            ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            : new BigDecimal("49.00");

    BigDecimal total =
        subtotal.subtract(discount).add(shipping)
            .setScale(2, RoundingMode.HALF_UP);

    Order order = new Order(
        authenticatedUserId,
        subtotal,
        discount,
        shipping,
        total,
        address,
        orderItems);

    // Reserve stock atomically before persisting the order
    for (CreateOrderRequest.CreateOrderItem requestedItem : request.items()) {
      try {
        productCatalogClient.reserveStock(Long.valueOf(requestedItem.productId()), requestedItem.quantity());
      } catch (Exception exception) {
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Product catalog is unavailable to reserve stock");
      }
    }

    return toResponse(orderRepository.save(order));
  }

  @Transactional(readOnly = true)
  public OrderResponse getOrder(
      String authenticatedUserId,
      String orderId) {

    Order order = orderRepository.findOwnedOrder(
            orderId,
            authenticatedUserId)
        .orElseThrow(() -> new OrderNotFoundException(orderId));

    return toResponse(order);
  }

  @Transactional(readOnly = true)
  public List<OrderResponse> getOrdersByUser(String authenticatedUserId) {
    return orderRepository.findAllByUserIdFetchItems(authenticatedUserId)
        .stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional
  public OrderResponse applyPaymentResult(
      String orderId,
      String paymentStatus) {

    Order order = orderRepository.findByIdFetchItems(orderId)
        .orElseThrow(() -> new OrderNotFoundException(orderId));

    order.applyPaymentResult(paymentStatus);

    return toResponse(orderRepository.save(order));
  }

  @Transactional
  public void cancelOrder(String userId, String orderId) {

    Order order = orderRepository.findOwnedOrder(orderId, userId)
        .orElseThrow(() -> new OrderNotFoundException(orderId));

    if (!order.getOrderStatus().equals("PENDING_PAYMENT")
        && !order.getOrderStatus().equals("PROCESSING")) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Order cannot be cancelled at this stage");
    }

    if ("FAILED".equals(order.getPaymentStatus())) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Order with failed payment cannot be cancelled");
    }

    // Restore stock for each item
    for (OrderItem item : order.getItems()) {
      try {
        productCatalogClient.restoreStock(Long.valueOf(item.getProductId()), item.getQuantity());
      } catch (Exception exception) {
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE,
            "Product catalog is unavailable to restore stock");
      }
    }

    order.cancel();
    orderRepository.save(order);
  }

  private ProductPricingResponse fetchProduct(String productId) {
    try {
      return productCatalogClient.getProduct(productId);
    } catch (HttpClientErrorException.NotFound exception) {
      throw new ResponseStatusException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          "Unknown product: " + productId);
    } catch (RestClientException exception) {
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE,
          "Product catalog is unavailable");
    }
  }

  private OrderResponse toResponse(Order order) {
    List<OrderItemResponse> itemResponses = order.getItems()
        .stream()
        .map(item -> new OrderItemResponse(
            item.getProductId(),
            item.getName(),
            item.getImage(),
            item.getPrice(),
            item.getQuantity()))
        .toList();

    ShippingAddress address = order.getShippingAddress();

    return new OrderResponse(
        order.getId(),
        order.getUserId(),
        itemResponses,
        new ShippingAddressResponse(
            address.getFullName(),
            address.getEmail(),
            address.getPhone(),
            address.getAddress(),
            address.getCity(),
            address.getState(),
            address.getPincode()),
        order.getSubtotal(),
        order.getDiscount(),
        order.getShipping(),
        order.getTotal(),
        order.getOrderStatus(),
        order.getPaymentStatus(),
        order.getCreatedAt() == null
            ? null
            : order.getCreatedAt().toString());
  }
}