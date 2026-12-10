package com.shopora.order.api;

import com.shopora.order.dto.WishlistResponse;
import com.shopora.order.service.WishlistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wishlist")
@CrossOrigin(origins = "*")
public class WishlistController {
  private static final Logger log = LoggerFactory.getLogger(WishlistController.class);

  private final WishlistService wishlistService;

  public WishlistController(WishlistService wishlistService) {
    this.wishlistService = wishlistService;
    log.info("WishlistController initialized");
  }

  @GetMapping
  public WishlistResponse getWishlist(@RequestHeader("X-User-Id") String resolvedUserId) {
    log.info("WishlistController.getWishlist called userId={}", resolvedUserId);
    return wishlistService.getWishlist(resolvedUserId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse addToWishlist(
      @RequestHeader("X-User-Id") String resolvedUserId, @RequestBody WishlistRequest request) {
    log.info("WishlistController.addToWishlist called userId={} productId={}", resolvedUserId, request.productId());
    return wishlistService.addToWishlist(resolvedUserId, request.productId());
  }

  @DeleteMapping("/{productId}")
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse removeFromWishlist(
      @RequestHeader("X-User-Id") String resolvedUserId, @PathVariable Long productId) {
    log.info("WishlistController.removeFromWishlist called userId={} productId={}", resolvedUserId, productId);
    return wishlistService.removeFromWishlist(resolvedUserId, productId);
  }

  @PostMapping("/toggle")
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse toggleWishlist(
      @RequestHeader("X-User-Id") String resolvedUserId, @RequestBody WishlistRequest request) {
    log.info("WishlistController.toggleWishlist called userId={} productId={}", resolvedUserId, request.productId());
    return wishlistService.toggleWishlist(resolvedUserId, request.productId());
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearWishlist(@RequestHeader("X-User-Id") String resolvedUserId) {
    log.info("WishlistController.clearWishlist called userId={}", resolvedUserId);
    wishlistService.clearWishlist(resolvedUserId);
  }

  public record WishlistRequest(Long productId) {}
}