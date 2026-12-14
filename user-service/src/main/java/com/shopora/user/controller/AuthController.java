package com.shopora.user.controller;

import com.shopora.user.dto.AuthResponse;
import com.shopora.user.dto.LoginRequest;
import com.shopora.user.dto.PasswordEncryptionKeyResponse;
import com.shopora.user.dto.RefreshTokenRequest;
import com.shopora.user.dto.RefreshTokenResponse;
import com.shopora.user.dto.RegisterRequest;
import com.shopora.user.dto.ResetPasswordRequest;
import com.shopora.user.dto.TokenValidationResponse;
import com.shopora.user.security.PasswordEncryptionService;
import com.shopora.user.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(
    name = "Authentication",
    description = "User registration, login, token validation, refresh, logout, and password reset")
@RestController
@RequestMapping(value = "/api/v1/auth", produces = MediaType.APPLICATION_JSON_VALUE)
public class AuthController {
  private static final Logger log = LoggerFactory.getLogger(AuthController.class);

  private final AuthService authService;
  private final PasswordEncryptionService passwordEncryptionService;

  public AuthController(
      AuthService authService, PasswordEncryptionService passwordEncryptionService) {
    this.authService = authService;
    this.passwordEncryptionService = passwordEncryptionService;
    log.info("AuthController initialized");
  }

  @Operation(summary = "Get the public key for encrypting passwords")
  @GetMapping("/public-key")
  public ResponseEntity<PasswordEncryptionKeyResponse> getPasswordEncryptionKey() {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(new PasswordEncryptionKeyResponse(passwordEncryptionService.getPublicKeyBase64()));
  }

  @Operation(
      summary = "Register a new user",
      description =
          "Creates a new user account with email and password. Returns access and refresh tokens "
              + "set as HttpOnly cookies.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "User registered",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = AuthResponse.class))),
    @ApiResponse(responseCode = "400", description = "Validation failed"),
    @ApiResponse(responseCode = "409", description = "Email already exists")
  })
  @PostMapping("/register")
  public ResponseEntity<AuthResponse> register(
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Registration request",
              required = true,
              schema = @Schema(implementation = RegisterRequest.class))
          @Valid
          @RequestBody
          RegisterRequest request) {
    log.info("AuthController.register called email={}", request.email());
    AuthResponse response = authService.register(request);
    return ResponseEntity.status(HttpStatus.CREATED)
        .headers(
            authCookieHeaders(
                response.accessToken(),
                response.expiresIn(),
                response.refreshToken(),
                response.refreshTokenExpiresIn()))
        .body(response);
  }

  @Operation(
      summary = "Authenticate user",
      description =
          "Validates email and password credentials. Returns access and refresh tokens "
              + "set as HttpOnly cookies.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Login successful",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = AuthResponse.class))),
    @ApiResponse(responseCode = "400", description = "Validation failed"),
    @ApiResponse(responseCode = "401", description = "Invalid email or password")
  })
  @PostMapping("/login")
  public ResponseEntity<AuthResponse> login(
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Login request",
              required = true,
              schema = @Schema(implementation = LoginRequest.class))
          @Valid
          @RequestBody
          LoginRequest request) {
    log.info("AuthController.login called email={}", request.email());
    AuthResponse response = authService.login(request);
    return ResponseEntity.ok()
        .headers(
            authCookieHeaders(
                response.accessToken(),
                response.expiresIn(),
                response.refreshToken(),
                response.refreshTokenExpiresIn()))
        .body(response);
  }

  @Operation(
      summary = "Validate JWT token",
      description =
          "Validates a Bearer token and returns token validation status with user details.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Token validation result",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = TokenValidationResponse.class))),
    @ApiResponse(responseCode = "401", description = "Missing or invalid Authorization header")
  })
  @PostMapping("/validate")
  public ResponseEntity<TokenValidationResponse> validate(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "Authorization",
              description = "Bearer token",
              required = true)
          @RequestHeader("Authorization")
          String authorization) {
    log.debug("AuthController.validate called");
    return ResponseEntity.ok(authService.validateToken(authorization));
  }

  @Operation(
      summary = "Refresh access token",
      description =
          "Exchanges a valid refresh token for a new access token and refresh token "
              + "(token rotation). Returns tokens set as HttpOnly cookies.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Token refreshed",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = RefreshTokenResponse.class))),
    @ApiResponse(responseCode = "400", description = "Validation failed"),
    @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")
  })
  @PostMapping("/refresh")
  public ResponseEntity<RefreshTokenResponse> refresh(
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Refresh token request",
              required = true,
              schema = @Schema(implementation = RefreshTokenRequest.class))
          @Valid
          @RequestBody
          RefreshTokenRequest request) {
    log.info("AuthController.refresh called");
    RefreshTokenResponse response = authService.refreshToken(request.refreshToken());
    return ResponseEntity.ok()
        .headers(
            authCookieHeaders(
                response.accessToken(),
                response.expiresIn(),
                response.refreshToken(),
                response.refreshTokenExpiresIn()))
        .body(response);
  }

  @Operation(
      summary = "Logout user",
      description = "Blacklists the access token and revokes all refresh tokens for the user.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Logged out"),
    @ApiResponse(responseCode = "401", description = "Missing or invalid Authorization header")
  })
  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(
      @Parameter(
              in = ParameterIn.HEADER,
              name = "Authorization",
              description = "Bearer token",
              required = true)
          @RequestHeader("Authorization")
          String authorization) {
    log.info("AuthController.logout called");
    authService.logout(authorization);
  }

  @Operation(
      summary = "Reset user password",
      description = "Resets the password for a user identified by email.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Password reset"),
    @ApiResponse(responseCode = "400", description = "Validation failed"),
    @ApiResponse(responseCode = "404", description = "User not found")
  })
  @PostMapping("/reset-password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resetPassword(
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Password reset request",
              required = true,
              schema = @Schema(implementation = ResetPasswordRequest.class))
          @RequestBody
          @Valid
          ResetPasswordRequest request) {
    log.info("AuthController.resetPassword called email={}", request.email());
    authService.resetPassword(request.email(), request.newPassword());
  }

  private HttpHeaders authCookieHeaders(
      String accessToken, long accessTtlSeconds, String refreshToken, long refreshTtlSeconds) {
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
        "%s=%s; HttpOnly; Secure; SameSite=Strict; Path=/; Max-Age=%d", name, value, maxAgeSeconds);
  }
}
