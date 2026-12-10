package com.shopora.user.controller;

import com.shopora.user.dto.AuthResponse;
import com.shopora.user.dto.LoginRequest;
import com.shopora.user.dto.RefreshTokenRequest;
import com.shopora.user.dto.RefreshTokenResponse;
import com.shopora.user.dto.RegisterRequest;
import com.shopora.user.dto.ResetPasswordRequest;
import com.shopora.user.dto.TokenValidationResponse;
import com.shopora.user.service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
  private static final Logger log = LoggerFactory.getLogger(AuthController.class);


  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
    log.info("AuthController initialized");
  }

  @PostMapping("/register")
  public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
    log.info("AuthController.register called email={}", request.email());
    AuthResponse response = authService.register(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .headers(authCookieHeaders(response.accessToken(), response.expiresIn(), response.refreshToken(), response.refreshTokenExpiresIn()))
        .body(response);
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
    log.info("AuthController.login called email={}", request.email());
    AuthResponse response = authService.login(request);
    return ResponseEntity.ok()
        .headers(authCookieHeaders(response.accessToken(), response.expiresIn(), response.refreshToken(), response.refreshTokenExpiresIn()))
        .body(response);
  }

  @PostMapping("/validate")
  public ResponseEntity<TokenValidationResponse> validate(
      @RequestHeader("Authorization") String authorization) {
    log.debug("AuthController.validate called");
    return ResponseEntity.ok(authService.validateToken(authorization));
  }

  @PostMapping("/refresh")
  public ResponseEntity<RefreshTokenResponse> refresh(
      @Valid @RequestBody RefreshTokenRequest request) {
    log.info("AuthController.refresh called");
    RefreshTokenResponse response = authService.refreshToken(request.refreshToken());
    return ResponseEntity.ok()
        .headers(authCookieHeaders(response.accessToken(), response.expiresIn(), response.refreshToken(), response.refreshTokenExpiresIn()))
        .body(response);
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(@RequestHeader("Authorization") String authorization) {
    log.info("AuthController.logout called");
    authService.logout(authorization);
  }

  @PostMapping("/reset-password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resetPassword(@RequestBody @Valid ResetPasswordRequest request) {
    log.info("AuthController.resetPassword called email={}", request.email());
    authService.resetPassword(request.email(), request.newPassword());
  }

  private HttpHeaders authCookieHeaders(String accessToken, long accessTtlSeconds,
      String refreshToken, long refreshTtlSeconds) {
    HttpHeaders headers = new HttpHeaders();
    headers.add(HttpHeaders.SET_COOKIE, accessTokenCookie(accessToken, accessTtlSeconds));
    headers.add(HttpHeaders.SET_COOKIE, refreshTokenCookie(refreshToken, refreshTtlSeconds));
    return headers;
  }

  private String accessTokenCookie(String value, long maxAgeSeconds) {
    return cookie("shopora_access_token", value, maxAgeSeconds);
  }

  private String refreshTokenCookie(String value, long maxAgeSeconds) {
    return cookie("shopora_refresh_token", value, maxAgeSeconds);
  }

  private String cookie(String name, String value, long maxAgeSeconds) {
    return String.format(
        "%s=%s; HttpOnly; Secure; SameSite=Strict; Path=/; Max-Age=%d",
        name, value, maxAgeSeconds);
  }
}
