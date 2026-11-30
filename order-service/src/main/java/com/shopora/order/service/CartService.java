package com.shopora.order.service;

import com.shopora.order.dto.CartItemResponse;
import com.shopora.order.dto.CartResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class CartService {
  private final ConcurrentHashMap<String, List<CartItemResponse>> carts = new ConcurrentHashMap<>();

  public CartResponse getCart(String userId) {
    List<CartItemResponse> items = carts.getOrDefault(userId, List.of());
    BigDecimal total =
        items.stream()
            .map(i -> i.price().multiply(BigDecimal.valueOf(i.quantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    return new CartResponse(userId, items, total);
  }

  public CartResponse saveCart(String userId, List<CartItemResponse> items) {
    carts.put(userId, List.copyOf(items));
    return getCart(userId);
  }

  public void clearCart(String userId) {
    carts.remove(userId);
  }
}
