package com.shopora.order.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.shopora.order.dto.WishlistItemResponse;
import com.shopora.order.dto.WishlistResponse;

@Service
public class WishlistService {
  private static final Logger log = LoggerFactory.getLogger(WishlistService.class);

  private final Map<String, Map<Long, WishlistItemResponse>> wishlists = new ConcurrentHashMap<>();

  public WishlistResponse getWishlist(String userId) {
    log.debug("getWishlist called userId={}", userId);
    Map<Long, WishlistItemResponse> items = wishlists.getOrDefault(userId, Map.of());
    List<WishlistItemResponse> itemList = items.values().stream().toList();
    log.debug("getWishlist returning userId={} itemCount={}", userId, itemList.size());
    return new WishlistResponse(userId, itemList, itemList.size());
  }

  public WishlistResponse addToWishlist(String userId, Long productId) {
    log.debug("addToWishlist called userId={} productId={}", userId, productId);
    
    Map<Long, WishlistItemResponse> userWishlist = wishlists.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
    
    if (!userWishlist.containsKey(productId)) {
      WishlistItemResponse item = new WishlistItemResponse(productId, Instant.now().toString());
      userWishlist.put(productId, item);
      log.info("Added to wishlist userId={} productId={}", userId, productId);
    }
    
    return getWishlist(userId);
  }

  public WishlistResponse removeFromWishlist(String userId, Long productId) {
    log.debug("removeFromWishlist called userId={} productId={}", userId, productId);
    
    Map<Long, WishlistItemResponse> userWishlist = wishlists.get(userId);
    if (userWishlist != null) {
      userWishlist.remove(productId);
      log.info("Removed from wishlist userId={} productId={}", userId, productId);
    }
    
    return getWishlist(userId);
  }

  public WishlistResponse toggleWishlist(String userId, Long productId) {
    log.debug("toggleWishlist called userId={} productId={}", userId, productId);
    
    Map<Long, WishlistItemResponse> userWishlist = wishlists.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
    
    if (userWishlist.containsKey(productId)) {
      userWishlist.remove(productId);
      log.info("Toggled off wishlist userId={} productId={}", userId, productId);
    } else {
      WishlistItemResponse item = new WishlistItemResponse(productId, Instant.now().toString());
      userWishlist.put(productId, item);
      log.info("Toggled on wishlist userId={} productId={}", userId, productId);
    }
    
    return getWishlist(userId);
  }

  public void clearWishlist(String userId) {
    log.debug("clearWishlist called userId={}", userId);
    wishlists.remove(userId);
    log.info("Wishlist cleared userId={}", userId);
  }
}