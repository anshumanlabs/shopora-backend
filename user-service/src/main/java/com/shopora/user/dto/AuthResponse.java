package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Authentication response")
public record AuthResponse(
    @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,
    @Schema(description = "JWT refresh token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String refreshToken,
    @Schema(description = "Token type", example = "Bearer") String tokenType,
    @Schema(description = "Access token expiry in seconds", example = "900") long expiresIn,
    @Schema(description = "Refresh token expiry in seconds", example = "604800")
        long refreshTokenExpiresIn,
    @Schema(description = "Authenticated user") UserResponse user) {

  public static AuthResponse from(
      String accessToken,
      String refreshToken,
      long expiresIn,
      long refreshTokenExpiresIn,
      com.shopora.user.entity.User user) {

    return new AuthResponse(
        accessToken,
        refreshToken,
        "Bearer",
        expiresIn,
        refreshTokenExpiresIn,
        new UserResponse(
            user.getId().toString(), user.getName(), user.getEmail(), user.getRole().name()));
  }
}
