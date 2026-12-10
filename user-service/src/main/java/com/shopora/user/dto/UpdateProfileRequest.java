package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Profile update request")
public record UpdateProfileRequest(
    @Schema(
            description = "User full name",
            example = "Rahul Sharma",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 120)
        String name,
    @Schema(
            description = "Email address",
            example = "rahul@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Email
        @Size(max = 180)
        String email) {}
