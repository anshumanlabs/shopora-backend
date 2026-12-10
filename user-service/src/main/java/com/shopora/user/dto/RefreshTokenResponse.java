package com.shopora.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Refresh token response")
public record RefreshTokenResponse(
    @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,
    @Schema(description = "JWT refresh token", example = "eyJhbGciOiJIUzI1NiJ9...")
        String refreshToken,
    @Schema(description = "Token type", example = "Bearer") String tokenType,
    @Schema(description = "Access token expiry in seconds", example = "900") long expiresIn,
    @Schema(description = "Refresh token expiry in seconds", example = "604800")
        long refreshTokenExpiresIn) {}
