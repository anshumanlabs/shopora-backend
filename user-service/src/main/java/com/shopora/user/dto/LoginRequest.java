package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "User login request")
public record LoginRequest(
    @Schema(
            description = "Email address",
            example = "rahul@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Email
        String email,
    @Schema(
            description = "Password",
            example = "Pass1234",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        String password,
    @Schema(description = "Remember me flag", example = "false") boolean rememberMe) {}
