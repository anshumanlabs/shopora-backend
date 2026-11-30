package com.shopora.user.dto;

import java.time.LocalDateTime;

public record AddressResponse(
    String id,
    String fullName,
    String email,
    String phone,
    String address,
    String city,
    String state,
    String pincode,
    boolean isDefault,
    LocalDateTime createdAt) {}