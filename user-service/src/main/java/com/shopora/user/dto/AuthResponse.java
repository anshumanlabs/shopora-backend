package com.shopora.user.dto;

import com.shopora.user.entity.User;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    String tokenType,
    long expiresIn,
    long refreshTokenExpiresIn,
    UserResponse user) {

  public static AuthResponse from(
      String accessToken, String refreshToken, long expiresIn, long refreshTokenExpiresIn, User user) {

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
