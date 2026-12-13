package com.shopora.order.api;

import com.shopora.order.dto.CartItemResponse;
import com.shopora.order.dto.CartResponse;
import com.shopora.order.service.CartService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Cart", description = "Shopping cart get, save, and clear operations")
@RestController
@RequestMapping(value = "/api/cart", produces = MediaType.APPLICATION_JSON_VALUE)
@CrossOrigin(origins = "*")
public class CartController {
  private static final Logger log = LoggerFactory.getLogger(CartController.class);

  private final CartService cartService;

  public CartController(CartService cartService) {
    this.cartService = cartService;
    log.info("CartController initialized");
  }

  @Operation(
      summary = "Get user's cart",
      description = "Returns the current shopping cart contents for the authenticated user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Cart returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = CartResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @GetMapping
  public CartResponse getCart(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId) {
    log.info("CartController.getCart called userId={}", resolvedUserId);
    return cartService.getCart(resolvedUserId);
  }

  @Operation(
      summary = "Save user's cart",
      description = "Replaces the user's shopping cart with the provided items.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Cart saved",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = CartResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @PutMapping
  @ResponseStatus(HttpStatus.OK)
  public CartResponse saveCart(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Cart items",
              required = true,
              schema = @Schema(implementation = CartItemResponse.class))
          @RequestBody
          List<CartItemResponse> items) {
    log.info(
        "CartController.saveCart called userId={} itemCount={}",
        resolvedUserId,
        items == null ? 0 : items.size());
    return cartService.saveCart(resolvedUserId, items);
  }

  @Operation(
      summary = "Clear user's cart",
      description = "Removes all items from the user's shopping cart.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Cart cleared"),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @DeleteMapping
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void clearCart(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String resolvedUserId) {
    log.info("CartController.clearCart called userId={}", resolvedUserId);
    cartService.clearCart(resolvedUserId);
  }
}
