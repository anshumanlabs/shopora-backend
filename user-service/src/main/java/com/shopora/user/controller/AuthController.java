package com.shopora.user.controller;

import com.shopora.user.dto.AuthResponse;
import com.shopora.user.dto.LoginRequest;
import com.shopora.user.dto.RegisterRequest;
import com.shopora.user.dto.RefreshTokenResponse;
import com.shopora.user.dto.ResetPasswordRequest;
import com.shopora.user.dto.TokenValidationResponse;
import com.shopora.user.service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
  }

  @PostMapping("/login")
  public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
    log.info("AuthController.login called email={}", request.email());
    return ResponseEntity.ok(authService.login(request));
  }

  @PostMapping("/validate")
  public ResponseEntity<TokenValidationResponse> validate(
      @RequestHeader("Authorization") String authorization) {
    log.debug("AuthController.validate called");
    return ResponseEntity.ok(authService.validateToken(authorization));
  }

  @PostMapping("/refresh")
  public ResponseEntity<RefreshTokenResponse> refresh(@RequestBody String refreshToken) {
    log.info("AuthController.refresh called");
    return ResponseEntity.ok(authService.refreshToken(refreshToken));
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
}
