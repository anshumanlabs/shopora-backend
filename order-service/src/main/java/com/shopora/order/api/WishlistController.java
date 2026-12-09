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
  public WishlistResponse getWishlist(@RequestParam(required = false) String userId) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("WishlistController.getWishlist called userId={}", resolvedUserId);
    return wishlistService.getWishlist(resolvedUserId);
  }

  @PostMapping
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse addToWishlist(
      @RequestParam(required = false) String userId, @RequestBody WishlistRequest request) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("WishlistController.addToWishlist called userId={} productId={}", resolvedUserId, request.productId());
    return wishlistService.addToWishlist(resolvedUserId, request.productId());
  }

  @DeleteMapping("/{productId}")
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse removeFromWishlist(
      @RequestParam(required = false) String userId, @PathVariable Long productId) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("WishlistController.removeFromWishlist called userId={} productId={}", resolvedUserId, productId);
    return wishlistService.removeFromWishlist(resolvedUserId, productId);
  }

  @PostMapping("/toggle")
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse toggleWishlist(
      @RequestParam(required = false) String userId, @RequestBody WishlistRequest request) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("WishlistController.toggleWishlist called userId={} productId={}", resolvedUserId, request.productId());
    return wishlistService.toggleWishlist(resolvedUserId, request.productId());
  }

  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearWishlist(@RequestParam(required = false) String userId) {
    String resolvedUserId = userId == null ? "guest" : userId;
    log.info("WishlistController.clearWishlist called userId={}", resolvedUserId);
    wishlistService.clearWishlist(resolvedUserId);
  }

  public record WishlistRequest(Long productId) {}
}