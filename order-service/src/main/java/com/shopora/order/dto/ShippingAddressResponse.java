package com.shopora.order.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Shipping address response")
public record ShippingAddressResponse(
    @Schema(description = "Full name", example = "Rahul Sharma") String fullName,
    @Schema(description = "Email", example = "rahul@example.com") String email,
    @Schema(description = "Phone", example = "+919876543210") String phone,
    @Schema(description = "Address", example = "123 MG Road") String address,
    @Schema(description = "City", example = "Bangalore") String city,
    @Schema(description = "State", example = "Karnataka") String state,
    @Schema(description = "Pincode", example = "560001") String pincode) {}
