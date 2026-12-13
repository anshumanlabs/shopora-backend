package com.shopora.order.api;

import com.shopora.order.dto.CreateOrderRequest;
import com.shopora.order.dto.OrderResponse;
import com.shopora.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(
    name = "Orders",
    description = "Order creation, retrieval, listing, and cancellation operations")
@RestController
@RequestMapping(value = "/api/orders", produces = MediaType.APPLICATION_JSON_VALUE)
public class OrderController {
  private static final Logger log = LoggerFactory.getLogger(OrderController.class);

  private final OrderService orderService;

  public OrderController(OrderService orderService) {
    this.orderService = orderService;
    log.info("OrderController initialized");
  }

  @Operation(
      summary = "Create an order",
      description =
          "Creates a new order from cart items. Validates product availability and "
              + "reserves stock atomically. Returns the created order with calculated pricing.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Order created",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = OrderResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(
        responseCode = "409",
        description = "Insufficient stock or order cannot be cancelled"),
    @ApiResponse(responseCode = "422", description = "Product unavailable"),
    @ApiResponse(responseCode = "503", description = "Product catalog unavailable")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public OrderResponse create(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String authenticatedUserId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Order creation request",
              required = true,
              schema = @Schema(implementation = CreateOrderRequest.class))
          @Valid
          @RequestBody
          CreateOrderRequest request) {

    log.info(
        "OrderController.create called user={} itemsCount={}",
        authenticatedUserId,
        request.items() == null ? 0 : request.items().size());
    return orderService.createOrder(authenticatedUserId, request);
  }

  @Operation(
      summary = "Create an order from cart",
      description =
          "Creates a new order from the user's cart contents. Same validation and "
              + "stock reservation as the standard create endpoint.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Order created",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = OrderResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "409", description = "Insufficient stock"),
    @ApiResponse(responseCode = "422", description = "Product unavailable"),
    @ApiResponse(responseCode = "503", description = "Product catalog unavailable")
  })
  @PostMapping("/from-cart")
  @ResponseStatus(HttpStatus.CREATED)
  public OrderResponse fromCart(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String authenticatedUserId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Order creation request",
              required = true,
              schema = @Schema(implementation = CreateOrderRequest.class))
          @Valid
          @RequestBody
          CreateOrderRequest request) {

    log.info(
        "OrderController.fromCart called user={} itemsCount={}",
        authenticatedUserId,
        request.items() == null ? 0 : request.items().size());
    return orderService.createOrder(authenticatedUserId, request);
  }

  @Operation(
      summary = "Get an order by ID",
      description = "Returns the details of a specific order owned by the authenticated user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Order found",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = OrderResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Order not found")
  })
  @GetMapping("/{id}")
  public OrderResponse get(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String authenticatedUserId,
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Order ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @PathVariable
          String id) {

    log.info("OrderController.get called orderId={} user={}", id, authenticatedUserId);
    return orderService.getOrder(authenticatedUserId, id);
  }

  @Operation(
      summary = "List all orders for a user",
      description =
          "Returns all orders belonging to the authenticated user, sorted by creation date.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "List of orders",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                array =
                    @io.swagger.v3.oas.annotations.media.ArraySchema(
                        schema = @Schema(implementation = OrderResponse.class)))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @GetMapping
  public List<OrderResponse> list(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String authenticatedUserId) {

    log.info("OrderController.list called user={}", authenticatedUserId);
    return orderService.getOrdersByUser(authenticatedUserId);
  }

  @Operation(
      summary = "Cancel an order",
      description =
          "Cancels an unpaid or early-processing order and restores reserved stock. "
              + "Cancellation is unavailable after packing begins.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Order cancelled"),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Order not found"),
    @ApiResponse(responseCode = "409", description = "Order cannot be cancelled at this stage"),
    @ApiResponse(
        responseCode = "503",
        description = "Product catalog unavailable for stock restore")
  })
  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void cancel(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String authenticatedUserId,
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Order ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @PathVariable
          String id) {

    log.info("OrderController.cancel called orderId={} user={}", id, authenticatedUserId);
    orderService.cancelOrder(authenticatedUserId, id);
  }

  @Operation(
      summary = "Request a return",
      description =
          "Requests a return for a delivered order. Demo mode advances the return lifecycle.")
  @ApiResponses({
    @ApiResponse(responseCode = "200", description = "Return requested"),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Order not found"),
    @ApiResponse(responseCode = "409", description = "Only delivered orders can be returned")
  })
  @PostMapping("/{id}/return")
  public OrderResponse requestReturn(
      @RequestHeader("X-User-Id") String authenticatedUserId, @PathVariable String id) {
    log.info("OrderController.requestReturn called orderId={} user={}", id, authenticatedUserId);
    return orderService.requestReturn(authenticatedUserId, id);
  }
}
