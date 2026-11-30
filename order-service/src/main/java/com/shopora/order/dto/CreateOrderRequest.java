package com.shopora.order.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateOrderRequest(
    @NotEmpty List<@Valid CreateOrderItem> items,
    @NotNull @Valid CreateShippingAddress shippingAddress) {

  public record CreateOrderItem(
      @NotBlank String productId,
      @Positive int quantity) {}

  public record CreateShippingAddress(
      @NotBlank String fullName,
      @NotBlank String email,
      @NotBlank String phone,
      @NotBlank String address,
      @NotBlank String city,
      @NotBlank String state,
      @NotBlank String pincode) {}
}