package com.shopora.payment.api;

import com.shopora.payment.dto.PaymentRequest;
import com.shopora.payment.dto.PaymentResponse;
import com.shopora.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@Tag(
    name = "Payments",
    description = "Payment creation, status polling, and order-based lookup operations")
@RestController
@RequestMapping(value = "/api/payments", produces = MediaType.APPLICATION_JSON_VALUE)
public class PaymentController {
  private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

  private final PaymentService paymentService;

  public PaymentController(PaymentService paymentService) {
    this.paymentService = paymentService;
    log.info("PaymentController initialized");
  }

  @Operation(
      summary = "Create a payment",
      description =
          "Creates a payment record for an order. The amount is fetched from the order service, "
              + "not from the client. Supports idempotency: one payment per order per user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Payment created",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = PaymentResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(
        responseCode = "400",
        description = "Invalid order amount or unsupported provider"),
    @ApiResponse(responseCode = "422", description = "Order has invalid payment amount")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public PaymentResponse create(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String authenticatedUserId,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Payment request",
              required = true,
              schema = @Schema(implementation = PaymentRequest.class))
          @Valid
          @RequestBody
          PaymentRequest request) {

    log.info(
        "PaymentController.create called user={} orderId={} provider={}",
        authenticatedUserId,
        request.orderId(),
        request.provider());
    return paymentService.createPayment(authenticatedUserId, request);
  }

  @Operation(
      summary = "Get payment status by ID",
      description = "Returns the current status and details of a payment by its payment ID.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Payment found",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = PaymentResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Payment not found")
  })
  @GetMapping("/{id}")
  public PaymentResponse status(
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
              description = "Payment ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @PathVariable
          String id) {

    log.info("PaymentController.status called paymentId={} user={}", id, authenticatedUserId);
    return paymentService.getPayment(authenticatedUserId, id);
  }

  @Operation(
      summary = "Get payment status by order ID",
      description = "Returns the payment record associated with a given order ID.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Payment found",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = PaymentResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Payment not found for this order")
  })
  @GetMapping
  public PaymentResponse byOrder(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "X-User-Id",
              description = "Authenticated user ID",
              required = true)
          @RequestHeader("X-User-Id")
          String authenticatedUserId,
      @Parameter(
              in = ParameterIn.QUERY,
              name = "orderId",
              description = "Order ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @RequestParam
          String orderId) {

    log.info("PaymentController.byOrder called orderId={} user={}", orderId, authenticatedUserId);
    return paymentService.getPaymentByOrder(authenticatedUserId, orderId);
  }

  // There is intentionally no public PATCH endpoint for payment status.
}
