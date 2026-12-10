package com.shopora.order.api;

import com.shopora.order.dto.WishlistResponse;
import com.shopora.order.service.WishlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Wishlist", description = "Wishlist get, add, remove, toggle, and clear operations")
@RestController
@RequestMapping(value = "/api/wishlist", produces = MediaType.APPLICATION_JSON_VALUE)
@CrossOrigin(origins = "*")
public class WishlistController {
  private static final Logger log = LoggerFactory.getLogger(WishlistController.class);

  private final WishlistService wishlistService;

  public WishlistController(WishlistService wishlistService) {
    this.wishlistService = wishlistService;
    log.info("WishlistController initialized");
  }

  @Operation(
      summary = "Get user's wishlist",
      description = "Returns all items in the user's wishlist.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Wishlist returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = WishlistResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @GetMapping
  public WishlistResponse getWishlist(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId) {
    log.info("WishlistController.getWishlist called userId={}", resolvedUserId);
    return wishlistService.getWishlist(resolvedUserId);
  }

  @Operation(
      summary = "Add item to wishlist",
      description = "Adds a product to the user's wishlist if not already present.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Item added",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = WishlistResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse addToWishlist(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Wishlist item request",
              required = true,
              schema = @Schema(implementation = WishlistRequest.class))
          @RequestBody
          WishlistRequest request) {
    log.info(
        "WishlistController.addToWishlist called userId={} productId={}",
        resolvedUserId,
        request.productId());
    return wishlistService.addToWishlist(resolvedUserId, request.productId());
  }

  @Operation(
      summary = "Remove item from wishlist",
      description = "Removes a product from the user's wishlist.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Item removed",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = WishlistResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @DeleteMapping("/{productId}")
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse removeFromWishlist(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId,
      @Parameter(
              in = ParameterIn.PATH,
              name = "productId",
              description = "Product ID",
              required = true,
              example = "1")
          @PathVariable
          Long productId) {
    log.info(
        "WishlistController.removeFromWishlist called userId={} productId={}",
        resolvedUserId,
        productId);
    return wishlistService.removeFromWishlist(resolvedUserId, productId);
  }

  @Operation(
      summary = "Toggle wishlist item",
      description =
          "Adds or removes a product from the user's wishlist depending on current state.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Wishlist toggled",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = WishlistResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @PostMapping("/toggle")
  @ResponseStatus(HttpStatus.OK)
  public WishlistResponse toggleWishlist(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Wishlist item request",
              required = true,
              schema = @Schema(implementation = WishlistRequest.class))
          @RequestBody
          WishlistRequest request) {
    log.info(
        "WishlistController.toggleWishlist called userId={} productId={}",
        resolvedUserId,
        request.productId());
    return wishlistService.toggleWishlist(resolvedUserId, request.productId());
  }

  @Operation(
      summary = "Clear user's wishlist",
      description = "Removes all items from the user's wishlist.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Wishlist cleared"),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearWishlist(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId) {
    log.info("WishlistController.clearWishlist called userId={}", resolvedUserId);
    wishlistService.clearWishlist(resolvedUserId);
  }

  @Schema(name = "WishlistRequest", description = "Wishlist item request payload")
  public record WishlistRequest(
      @Schema(
              description = "Product ID to add to wishlist",
              example = "1",
              requiredMode = Schema.RequiredMode.REQUIRED)
          Long productId) {}
}
