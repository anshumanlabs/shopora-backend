package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Password reset request")
public record ResetPasswordRequest(
    @Schema(
            description = "Email address",
            example = "rahul@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Email(message = "Enter a valid email")
        String email,
    @Schema(
            description = "New password (8-12 chars)",
            example = "NewPass5678",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(min = 8, max = 12, message = "Password must be 8-12 characters")
        @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,12}$",
            message =
                "Password must contain at least one uppercase letter, one lowercase letter, and one number")
        String newPassword) {}
