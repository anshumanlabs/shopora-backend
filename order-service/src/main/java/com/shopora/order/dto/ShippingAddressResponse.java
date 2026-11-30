package com.shopora.order.dto;

public record ShippingAddressResponse(
    String fullName,
    String email,
    String phone,
    String address,
    String city,
    String state,
    String pincode) {}