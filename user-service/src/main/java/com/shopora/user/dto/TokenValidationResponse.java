package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Token validation response")
public record TokenValidationResponse(
    @Schema(description = "Token valid flag", example = "true") boolean valid,
    @Schema(description = "User ID", example = "user-123") String userId,
    @Schema(description = "Email address", example = "rahul@example.com") String email,
    @Schema(description = "User role", example = "CUSTOMER") String role) {}
