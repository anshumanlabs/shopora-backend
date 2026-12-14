package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "User registration request")
public record RegisterRequest(
    @Schema(
            description = "User full name",
            example = "Rahul Sharma",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 120)
        String name,
    @Schema(
            description = "Email address",
            example = "rahul@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Email(message = "Enter a valid email")
        String email,
    @Schema(
            description = "RSA-OAEP encrypted password, Base64 encoded",
            example = "Base64-encoded ciphertext",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 512, message = "Encrypted password is too long")
        String password) {}
