package com.shopora.order.service;

import com.shopora.order.dto.CartItemResponse;
import com.shopora.order.dto.CartResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class CartService {
  private static final Logger log = LoggerFactory.getLogger(CartService.class);

  private final ConcurrentHashMap<String, List<CartItemResponse>> carts = new ConcurrentHashMap<>();

  public CartResponse getCart(String userId) {
    log.debug("getCart called userId={}", userId);
    List<CartItemResponse> items = carts.getOrDefault(userId, List.of());
    BigDecimal total =
        items.stream()
            .map(i -> i.price().multiply(BigDecimal.valueOf(i.quantity())))
            .reduce(BigDecimal.ZERO, (a, b) -> a.add(b));
    log.debug("getCart returning userId={} itemCount={} total={}", userId, items.size(), total);
    return new CartResponse(userId, items, total);
  }

  public CartResponse saveCart(String userId, List<CartItemResponse> items) {
    log.debug("saveCart called userId={} itemCount={}", userId, items == null ? 0 : items.size());
    carts.put(userId, List.copyOf(items));
    return getCart(userId);
  }

  public void clearCart(String userId) {
    log.debug("clearCart called userId={}", userId);
    carts.remove(userId);
    log.info("Cart cleared userId={}", userId);
  }
}
