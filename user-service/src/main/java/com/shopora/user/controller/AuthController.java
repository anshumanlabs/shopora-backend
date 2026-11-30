package com.shopora.user.controller;

import com.shopora.user.dto.AuthResponse;
import com.shopora.user.dto.LoginRequest;
import com.shopora.user.dto.RegisterRequest;
import com.shopora.user.dto.RefreshTokenResponse;
import com.shopora.user.dto.ResetPasswordRequest;
import com.shopora.user.dto.TokenValidationResponse;
import com.shopora.user.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/register")
  public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
    return ResponseEntity.ok(authService.login(request));
  }

  @PostMapping("/validate")
  public ResponseEntity<TokenValidationResponse> validate(
      @RequestHeader("Authorization") String authorization) {
    return ResponseEntity.ok(authService.validateToken(authorization));
  }

  @PostMapping("/refresh")
  public ResponseEntity<RefreshTokenResponse> refresh(@RequestBody String refreshToken) {
    return ResponseEntity.ok(authService.refreshToken(refreshToken));
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(@RequestHeader("Authorization") String authorization) {
    authService.logout(authorization);
  }

  @PostMapping("/reset-password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resetPassword(@RequestBody @Valid ResetPasswordRequest request) {
    authService.resetPassword(request.email(), request.newPassword());
  }
}
