package com.shopora.order.api;

import com.shopora.order.dto.CartItemResponse;
import com.shopora.order.dto.CartResponse;
import com.shopora.order.service.CartService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@CrossOrigin(origins = "*")
public class CartController {
  private static final Logger log = LoggerFactory.getLogger(CartController.class);

  private final CartService cartService;

  public CartController(CartService cartService) {
    this.cartService = cartService;
    log.info("CartController initialized");
  }

  @GetMapping
  public CartResponse getCart(@RequestParam(required = false) String userId) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("CartController.getCart called userId={}", resolvedUserId);
    return cartService.getCart(resolvedUserId);
  }

  @PutMapping
  @ResponseStatus(HttpStatus.OK)
  public CartResponse saveCart(
      @RequestParam(required = false) String userId, @RequestBody List<CartItemResponse> items) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("CartController.saveCart called userId={} itemCount={}",
        resolvedUserId, items == null ? 0 : items.size());
    return cartService.saveCart(resolvedUserId, items);
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearCart(@RequestParam(required = false) String userId) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("CartController.clearCart called userId={}", resolvedUserId);
    cartService.clearCart(resolvedUserId);
  }
}
