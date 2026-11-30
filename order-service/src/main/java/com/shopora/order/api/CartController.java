package com.shopora.order.api;

import com.shopora.order.dto.CartItemResponse;
import com.shopora.order.dto.CartResponse;
import com.shopora.order.service.CartService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@CrossOrigin(origins = "*")
public class CartController {
  private final CartService cartService;

  public CartController(CartService cartService) {
    this.cartService = cartService;
  }

  @GetMapping
  public CartResponse getCart(@RequestParam(required = false) String userId) {
    return cartService.getCart(userId == null ? "guest" : userId);
  }

  @PutMapping
  @ResponseStatus(HttpStatus.OK)
  public CartResponse saveCart(
      @RequestParam(required = false) String userId, @RequestBody List<CartItemResponse> items) {
    return cartService.saveCart(userId == null ? "guest" : userId, items);
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearCart(@RequestParam(required = false) String userId) {
    cartService.clearCart(userId == null ? "guest" : userId);
  }
}
