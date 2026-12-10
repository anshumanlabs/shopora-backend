package com.shopora.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

@Schema(description = "Order creation request")
public record CreateOrderRequest(
    @Schema(description = "Ordered items (1-100)", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty
        @Size(max = 100)
        List<@Valid CreateOrderItem> items,
    @Schema(description = "Shipping address", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull
        @Valid
        CreateShippingAddress shippingAddress) {

  @Schema(description = "Ordered product")
  public record CreateOrderItem(
      @Schema(
              description = "Product ID",
              example = "550e8400-e29b-41d4-a716-446655440000",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String productId,
      @Schema(description = "Quantity", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
          @Positive
          int quantity) {}

  @Schema(description = "Shipping address details")
  public record CreateShippingAddress(
      @Schema(
              description = "Full name",
              example = "Rahul Sharma",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String fullName,
      @Schema(
              description = "Email",
              example = "rahul@example.com",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String email,
      @Schema(
              description = "Phone",
              example = "+919876543210",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String phone,
      @Schema(
              description = "Address",
              example = "123 MG Road",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String address,
      @Schema(
              description = "City",
              example = "Bangalore",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String city,
      @Schema(
              description = "State",
              example = "Karnataka",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String state,
      @Schema(
              description = "Pincode",
              example = "560001",
              requiredMode = Schema.RequiredMode.REQUIRED)
          @NotBlank
          String pincode) {}
}
