package com.shopora.order.service;

import com.shopora.order.dto.CreateOrderRequest;
import com.shopora.order.dto.OrderItemResponse;
import com.shopora.order.dto.OrderResponse;
import com.shopora.order.dto.ShippingAddressResponse;
import com.shopora.order.exception.OrderNotFoundException;
import com.shopora.order.model.Order;
import com.shopora.order.model.OrderItem;
import com.shopora.order.model.OrderStatus;
import com.shopora.order.model.ShippingAddress;
import com.shopora.order.repository.OrderRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
  private static final Logger log = LoggerFactory.getLogger(OrderService.class);

  private final OrderRepository orderRepository;
  private final ProductCatalogClient productCatalogClient;

  public OrderService(OrderRepository orderRepository, ProductCatalogClient productCatalogClient) {

    this.orderRepository = orderRepository;
    this.productCatalogClient = productCatalogClient;
    log.info("OrderService initialized");
  }

  @Transactional
  public OrderResponse createOrder(String authenticatedUserId, CreateOrderRequest request) {

    log.debug(
        "createOrder called for user={} itemsCount={}",
        authenticatedUserId,
        request.items() == null ? 0 : request.items().size());

    if (authenticatedUserId == null || authenticatedUserId.isBlank()) {
      log.warn("createOrder rejected: missing authentication for user={}", authenticatedUserId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    ShippingAddress address =
        new ShippingAddress(
            request.shippingAddress().fullName(),
            request.shippingAddress().email(),
            request.shippingAddress().phone(),
            request.shippingAddress().address(),
            request.shippingAddress().city(),
            request.shippingAddress().state(),
            request.shippingAddress().pincode());

    List<OrderItem> orderItems = new ArrayList<>();
    BigDecimal subtotal = BigDecimal.ZERO;

    Map<String, Integer> quantitiesByProduct = new LinkedHashMap<>();
    for (CreateOrderRequest.CreateOrderItem requestedItem : request.items()) {
      Integer existingQuantity = quantitiesByProduct.get(requestedItem.productId());
      quantitiesByProduct.put(
          requestedItem.productId(),
          existingQuantity == null
              ? requestedItem.quantity()
              : existingQuantity + requestedItem.quantity());
    }

    for (Map.Entry<String, Integer> entry : quantitiesByProduct.entrySet()) {
      CreateOrderRequest.CreateOrderItem requestedItem =
          new CreateOrderRequest.CreateOrderItem(entry.getKey(), entry.getValue());
      ProductPricingResponse product = fetchProduct(requestedItem.productId());

      if (product == null || !product.active()) {
        log.warn(
            "createOrder rejected: product unavailable productId={} user={}",
            requestedItem.productId(),
            authenticatedUserId);
        throw new ResponseStatusException(
            HttpStatus.UNPROCESSABLE_CONTENT,
            "Product is unavailable: " + requestedItem.productId());
      }

      if (product.stock() < requestedItem.quantity()) {
        log.warn(
            "createOrder rejected: insufficient stock productId={} requested={} available={} user={}",
            requestedItem.productId(),
            requestedItem.quantity(),
            product.stock(),
            authenticatedUserId);
        throw new ResponseStatusException(
            HttpStatus.CONFLICT, "Insufficient stock for product: " + requestedItem.productId());
      }

      BigDecimal price = product.price().setScale(2, RoundingMode.HALF_UP);

      subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(requestedItem.quantity())));

      orderItems.add(
          new OrderItem(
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

    BigDecimal total = subtotal.subtract(discount).add(shipping).setScale(2, RoundingMode.HALF_UP);

    log.debug(
        "createOrder pricing calculated user={} subtotal={} discount={} shipping={} total={}",
        authenticatedUserId,
        subtotal,
        discount,
        shipping,
        total);

    Order order =
        new Order(authenticatedUserId, subtotal, discount, shipping, total, address, orderItems);

    // Reserve stock atomically before persisting the order
    List<CreateOrderRequest.CreateOrderItem> reservedItems = new ArrayList<>();
    for (Map.Entry<String, Integer> entry : quantitiesByProduct.entrySet()) {
      CreateOrderRequest.CreateOrderItem requestedItem =
          new CreateOrderRequest.CreateOrderItem(entry.getKey(), entry.getValue());
      try {
        productCatalogClient.reserveStock(
            Long.valueOf(requestedItem.productId()), requestedItem.quantity());
        reservedItems.add(requestedItem);
        log.debug(
            "createOrder stock reserved productId={} quantity={} user={}",
            requestedItem.productId(),
            requestedItem.quantity(),
            authenticatedUserId);
      } catch (RestClientException | IllegalArgumentException exception) {
        for (CreateOrderRequest.CreateOrderItem reserved : reservedItems) {
          try {
            productCatalogClient.restoreStock(
                Long.valueOf(reserved.productId()), reserved.quantity());
          } catch (RestClientException rollbackException) {
            log.error(
                "createOrder rollback failed productId={} quantity={} orderId unavailable error={}",
                reserved.productId(),
                reserved.quantity(),
                rollbackException.getMessage(),
                rollbackException);
          }
        }
        log.error(
            "createOrder stock reservation failed productId={} quantity={} user={} error={}",
            requestedItem.productId(),
            requestedItem.quantity(),
            authenticatedUserId,
            exception.getMessage(),
            exception);
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE, "Product catalog is unavailable to reserve stock");
      }
    }

    try {
      Order saved = orderRepository.save(order);
      log.info(
          "Order created orderId={} user={} total={} status={}",
          saved.getId(),
          authenticatedUserId,
          saved.getTotal(),
          saved.getOrderStatus());
      return toResponse(saved);
    } catch (RuntimeException exception) {
      for (CreateOrderRequest.CreateOrderItem reserved : reservedItems) {
        try {
          productCatalogClient.restoreStock(
              Long.valueOf(reserved.productId()), reserved.quantity());
        } catch (RestClientException rollbackException) {
          log.error(
              "createOrder persistence rollback failed productId={} quantity={} error={}",
              reserved.productId(),
              reserved.quantity(),
              rollbackException.getMessage(),
              rollbackException);
        }
      }
      throw exception;
    }
  }

  @Transactional(readOnly = true)
  public OrderResponse getOrder(String authenticatedUserId, String orderId) {

    log.debug("getOrder called orderId={} user={}", orderId, authenticatedUserId);

    Order order =
        orderRepository
            .findOwnedOrder(orderId, authenticatedUserId)
            .orElseThrow(
                () -> {
                  log.warn("getOrder not found orderId={} user={}", orderId, authenticatedUserId);
                  return new OrderNotFoundException(orderId);
                });

    log.info(
        "getOrder retrieved orderId={} user={} status={}",
        orderId,
        authenticatedUserId,
        order.getOrderStatus());
    return toResponse(order);
  }

  @Transactional(readOnly = true)
  public List<OrderResponse> getOrdersByUser(String authenticatedUserId) {
    log.debug("getOrdersByUser called user={}", authenticatedUserId);

    List<OrderResponse> orders =
        orderRepository.findAllByUserIdFetchItems(authenticatedUserId).stream()
            .map(this::toResponse)
            .toList();

    log.info("getOrdersByUser retrieved user={} orderCount={}", authenticatedUserId, orders.size());
    return orders;
  }

  @Transactional
  public OrderResponse applyPaymentResult(String orderId, String paymentStatus) {

    log.debug("applyPaymentResult called orderId={} paymentStatus={}", orderId, paymentStatus);

    Order order =
        orderRepository
            .findByIdFetchItems(orderId)
            .orElseThrow(
                () -> {
                  log.warn("applyPaymentResult not found orderId={}", orderId);
                  return new OrderNotFoundException(orderId);
                });

    String previousStatus = order.getPaymentStatus();
    order.applyPaymentResult(paymentStatus);

    Order saved = orderRepository.save(order);
    log.info(
        "Payment applied orderId={} previousStatus={} newStatus={}",
        orderId,
        previousStatus,
        paymentStatus);
    return toResponse(saved);
  }

  @Transactional
  public OrderResponse requestReturn(String userId, String orderId) {
    Order order =
        orderRepository
            .findOwnedOrder(orderId, userId)
            .orElseThrow(() -> new OrderNotFoundException(orderId));

    try {
      order.requestReturn();
    } catch (IllegalStateException exception) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
    }
    return toResponse(orderRepository.save(order));
  }

  @Transactional
  public OrderResponse decideReturn(String orderId, boolean approved) {
    Order order =
        orderRepository
            .findByIdFetchItems(orderId)
            .orElseThrow(() -> new OrderNotFoundException(orderId));

    try {
      order.decideReturn(approved);
    } catch (IllegalStateException exception) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage(), exception);
    }
    return toResponse(orderRepository.save(order));
  }

  @Transactional
  public void cancelOrder(String userId, String orderId) {

    log.debug("cancelOrder called orderId={} userId={}", orderId, userId);

    Order order =
        orderRepository
            .findOwnedOrder(orderId, userId)
            .orElseThrow(
                () -> {
                  log.warn("cancelOrder not found orderId={} userId={}", orderId, userId);
                  return new OrderNotFoundException(orderId);
                });

    if (!List.of(
            OrderStatus.PENDING_PAYMENT.name(),
            OrderStatus.PAYMENT_FAILED.name(),
            OrderStatus.PROCESSING.name(),
            OrderStatus.CONFIRMED.name())
        .contains(order.getOrderStatus())) {
      log.warn(
          "cancelOrder rejected: order not cancellable orderId={} status={} userId={}",
          orderId,
          order.getOrderStatus(),
          userId);
      throw new ResponseStatusException(
          HttpStatus.CONFLICT, "Order cannot be cancelled at this stage");
    }

    // Restore stock for each item
    for (OrderItem item : order.getItems()) {
      try {
        productCatalogClient.restoreStock(Long.valueOf(item.getProductId()), item.getQuantity());
        log.debug(
            "cancelOrder stock restored productId={} quantity={} orderId={}",
            item.getProductId(),
            item.getQuantity(),
            orderId);
      } catch (RestClientException | IllegalArgumentException exception) {
        log.error(
            "cancelOrder stock restore failed productId={} quantity={} orderId={} error={}",
            item.getProductId(),
            item.getQuantity(),
            orderId,
            exception.getMessage(),
            exception);
        throw new ResponseStatusException(
            HttpStatus.SERVICE_UNAVAILABLE, "Product catalog is unavailable to restore stock");
      }
    }

    order.cancel();
    orderRepository.save(order);
    log.info("Order cancelled orderId={} userId={}", orderId, userId);
  }

  private ProductPricingResponse fetchProduct(String productId) {
    log.debug("fetchProduct called productId={}", productId);

    try {
      ProductPricingResponse product = productCatalogClient.getProduct(productId);
      if (product == null) {
        log.warn("fetchProduct returned null productId={}", productId);
      } else {
        log.debug(
            "fetchProduct found productId={} active={} stock={}",
            productId,
            product.active(),
            product.stock());
      }
      return product;
    } catch (HttpClientErrorException.NotFound exception) {
      log.warn("fetchProduct not found productId={}", productId);
      throw new ResponseStatusException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Unknown product: " + productId);
    } catch (RestClientException exception) {
      log.error(
          "fetchProduct catalog unavailable productId={} error={}",
          productId,
          exception.getMessage(),
          exception);
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE, "Product catalog is unavailable");
    }
  }

  private OrderResponse toResponse(Order order) {
    log.debug("toResponse converting orderId={}", order.getId());
    List<OrderItemResponse> itemResponses =
        order.getItems().stream()
            .map(
                item ->
                    new OrderItemResponse(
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
        order.getReturnStatus(),
        order.getPaymentStatus(),
        order.getCreatedAt() == null ? null : order.getCreatedAt().toString());
  }
}
