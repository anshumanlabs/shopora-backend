package com.shopora.order.api;

import com.shopora.order.dto.OrderResponse;
import com.shopora.order.model.Order;
import com.shopora.order.repository.OrderRepository;
import com.shopora.order.service.OrderService;
import com.shopora.order.service.PaymentNotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(
    name = "Internal Service Callbacks",
    description = "Internal order and payment callbacks protected by a shared secret")
@RestController
@RequestMapping(value = "/internal", produces = MediaType.APPLICATION_JSON_VALUE)
public class InternalPaymentController {
  private static final Logger log = LoggerFactory.getLogger(InternalPaymentController.class);

  private final PaymentNotificationService notificationService;
  private final OrderService orderService;
  private final OrderRepository orderRepository;
  private final String internalSecret;

  public InternalPaymentController(
      PaymentNotificationService notificationService,
      OrderService orderService,
      OrderRepository orderRepository,
      @Value("${app.internal.shared-secret}") String internalSecret) {

    this.notificationService = notificationService;
    this.orderService = orderService;
    this.orderRepository = orderRepository;
    this.internalSecret = internalSecret;
    log.info("InternalPaymentController initialized");
  }

  @Operation(
      summary = "Get order payment details (internal)",
      description =
          "Returns order total for payment processing. Protected by X-Internal-Secret header.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Payment details returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = PaymentOrderDetails.class))),
    @ApiResponse(responseCode = "401", description = "Invalid internal credential"),
    @ApiResponse(responseCode = "403", description = "Order does not belong to user"),
    @ApiResponse(responseCode = "404", description = "Order not found")
  })
  @GetMapping("/orders/{orderId}/payment-details")
  public PaymentOrderDetails getPaymentDetails(
      @Parameter(
              in = ParameterIn.PATH,
              name = "orderId",
              description = "Order ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @PathVariable
          String orderId,
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-Internal-Secret",
              description = "Internal service shared secret",
              required = true)
          @RequestHeader("X-Internal-Secret")
          String suppliedSecret,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "userId",
              description = "User ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @RequestParam
          String userId) {

    log.debug(
        "InternalPaymentController.getPaymentDetails called orderId={} userId={}", orderId, userId);

    if (!constantTimeEquals(internalSecret, suppliedSecret)) {
      log.warn(
          "InternalPaymentController.getPaymentDetails rejected: invalid secret orderId={} userId={}",
          orderId,
          userId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal credential");
    }

    Order order =
        orderRepository
            .findById(orderId)
            .orElseThrow(
                () -> {
                  log.warn(
                      "InternalPaymentController.getPaymentDetails not found orderId={}", orderId);
                  return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found");
                });

    if (!order.getUserId().equals(userId)) {
      log.warn(
          "InternalPaymentController.getPaymentDetails rejected: order ownership mismatch orderId={} userId={} owner={}",
          orderId,
          userId,
          order.getUserId());
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Order does not belong to user");
    }

    log.info(
        "InternalPaymentController.getPaymentDetails returned orderId={} amount={}",
        orderId,
        order.getTotal());
    return new PaymentOrderDetails(order.getId(), order.getTotal());
  }

  @Operation(
      summary = "Notify order of payment result (internal)",
      description =
          "Updates order payment status after payment completion. Protected by X-Internal-Secret header.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Payment result applied",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = OrderResponse.class))),
    @ApiResponse(responseCode = "401", description = "Invalid internal credential")
  })
  @PostMapping("/payments/{orderId}/result")
  public OrderResponse paymentResult(
      @Parameter(
              in = ParameterIn.PATH,
              name = "orderId",
              description = "Order ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @PathVariable
          String orderId,
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-Internal-Secret",
              description = "Internal service shared secret",
              required = true)
          @RequestHeader("X-Internal-Secret")
          String suppliedSecret,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "status",
              description = "Payment status (SUCCESS/FAILED)",
              required = true,
              example = "SUCCESS")
          @RequestParam
          String status) {

    log.info(
        "InternalPaymentController.paymentResult called orderId={} status={}", orderId, status);

    if (!constantTimeEquals(internalSecret, suppliedSecret)) {
      log.warn(
          "InternalPaymentController.paymentResult rejected: invalid secret orderId={}", orderId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal credential");
    }

    log.debug(
        "InternalPaymentController.paymentResult delegating to notificationService orderId={}",
        orderId);
    return notificationService.handlePaymentResult(orderId, status);
  }

  @Operation(
      summary = "Approve or reject an order return (internal)",
      description = "Applies a return decision. Protected by X-Internal-Secret.")
  @PostMapping("/orders/{orderId}/return-decision")
  public OrderResponse returnDecision(
      @PathVariable String orderId,
      @RequestHeader("X-Internal-Secret") String suppliedSecret,
      @RequestParam boolean approved) {
    if (!constantTimeEquals(internalSecret, suppliedSecret)) {
      log.warn(
          "InternalPaymentController.returnDecision rejected: invalid secret orderId={}", orderId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal credential");
    }

    log.info(
        "InternalPaymentController.returnDecision called orderId={} approved={}",
        orderId,
        approved);
    return orderService.decideReturn(orderId, approved);
  }

  @Operation(
      summary = "Check if user purchased a product (internal)",
      description =
          "Checks if a user has a successful order containing the given product. "
              + "Protected by X-Internal-Secret header.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Purchase status returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = Boolean.class))),
    @ApiResponse(responseCode = "401", description = "Invalid internal credential")
  })
  @GetMapping("/payments/orders/purchased")
  public boolean isPurchased(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-Internal-Secret",
              description = "Internal service shared secret",
              required = true)
          @RequestHeader("X-Internal-Secret")
          String suppliedSecret,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "userId",
              description = "User ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @RequestParam
          String userId,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "productId",
              description = "Product ID",
              required = true,
              example = "1")
          @RequestParam
          String productId) {

    log.debug(
        "InternalPaymentController.isPurchased called userId={} productId={}", userId, productId);

    if (!constantTimeEquals(internalSecret, suppliedSecret)) {
      log.warn("InternalPaymentController.isPurchased rejected: invalid secret userId={}", userId);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid internal credential");
    }

    boolean purchased = orderRepository.countPurchasedOrders(userId, productId) > 0;
    log.info(
        "InternalPaymentController.isPurchased userId={} productId={} purchased={}",
        userId,
        productId,
        purchased);
    return purchased;
  }

  private boolean constantTimeEquals(String expected, String supplied) {
    if (expected == null || supplied == null || expected.isBlank()) {
      return false;
    }

    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.UTF_8), supplied.getBytes(StandardCharsets.UTF_8));
  }

  @Schema(name = "PaymentOrderDetails", description = "Order payment details for internal use")
  public record PaymentOrderDetails(
      @Schema(description = "Order ID", example = "550e8400-e29b-41d4-a716-446655440000")
          String orderId,
      @Schema(description = "Order total amount", example = "1499.00") BigDecimal amount) {}
}
