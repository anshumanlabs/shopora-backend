package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "User response")
public record UserResponse(
    @Schema(description = "User ID", example = "user-123") String id,
    @Schema(description = "User name", example = "Rahul Sharma") String name,
    @Schema(description = "Email address", example = "rahul@example.com") String email,
    @Schema(description = "User role", example = "CUSTOMER") String role) {}
