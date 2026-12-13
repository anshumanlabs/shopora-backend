package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Address response")
public record AddressResponse(
    @Schema(description = "Address ID", example = "addr-123") String id,
    @Schema(description = "Full name", example = "Rahul Sharma") String fullName,
    @Schema(description = "Email", example = "rahul@example.com") String email,
    @Schema(description = "Phone", example = "+919876543210") String phone,
    @Schema(description = "Address line", example = "123 MG Road") String address,
    @Schema(description = "City", example = "Bangalore") String city,
    @Schema(description = "State", example = "Karnataka") String state,
    @Schema(description = "Pincode", example = "560001") String pincode,
    @Schema(description = "Is default address", example = "true") boolean isDefault,
    @Schema(description = "Created at", example = "2024-01-15T10:30:00") LocalDateTime createdAt) {}
