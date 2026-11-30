package com.shopora.user.dto;

import com.shopora.user.entity.User;

public record AuthResponse(
    String accessToken, String refreshToken, String tokenType, long expiresIn, UserResponse user) {

  public static AuthResponse from(
      String accessToken, String refreshToken, long expiresIn, User user) {

    return new AuthResponse(
        accessToken,
        refreshToken,
        "Bearer",
        expiresIn,
        new UserResponse(
            user.getId().toString(), user.getName(), user.getEmail(), user.getRole().name()));
  }
}
