package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Address creation/update request")
public record AddressRequest(
    @Schema(
            description = "Full name",
            example = "Rahul Sharma",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 120)
        String fullName,
    @Schema(
            description = "Email",
            example = "rahul@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Email
        @Size(max = 180)
        String email,
    @Schema(
            description = "Phone",
            example = "+919876543210",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Pattern(regexp = "^[0-9+() -]{7,20}$")
        String phone,
    @Schema(
            description = "Address line",
            example = "123 MG Road",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 500)
        String address,
    @Schema(
            description = "City",
            example = "Bangalore",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 100)
        String city,
    @Schema(
            description = "State",
            example = "Karnataka",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 100)
        String state,
    @Schema(
            description = "Pincode",
            example = "560001",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Pattern(regexp = "^[A-Za-z0-9 -]{3,12}$")
        String pincode,
    @Schema(description = "Is default address", example = "false") boolean isDefault) {}
