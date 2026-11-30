package com.shopora.user.service;

import java.time.Instant;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shopora.user.dto.AuthResponse;
import com.shopora.user.dto.LoginRequest;
import com.shopora.user.dto.RefreshTokenResponse;
import com.shopora.user.dto.RegisterRequest;
import com.shopora.user.dto.TokenValidationResponse;
import com.shopora.user.entity.RefreshToken;
import com.shopora.user.entity.Role;
import com.shopora.user.entity.User;
import com.shopora.user.repository.RefreshTokenRepository;
import com.shopora.user.repository.UserRepository;
import com.shopora.user.security.JwtService;

@Service
@Transactional
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final RefreshTokenRepository refreshTokenRepository;

  public AuthService(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      RefreshTokenRepository refreshTokenRepository) {

    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.refreshTokenRepository = refreshTokenRepository;
  }

  public AuthResponse register(RegisterRequest request) {

    String email = request.email().trim().toLowerCase();

    if (userRepository.existsByEmailIgnoreCase(email)) {
      throw new IllegalArgumentException("An account with this email already exists");
    }

    User user = new User();

    user.setName(request.name().trim());
    user.setEmail(email);
    user.setPassword(passwordEncoder.encode(request.password()));
    user.setRole(Role.CUSTOMER);

    userRepository.save(user);

    return createAuthResponse(user);
  }

  public AuthResponse login(LoginRequest request) {

    User user =
        userRepository
            .findByEmailIgnoreCase(request.email().trim())
            .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

    if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPassword())) {
      throw new IllegalArgumentException("Invalid email or password");
    }

    return createAuthResponse(user);
  }

  public TokenValidationResponse validateToken(String token) {

    String jwt = token != null && token.startsWith("Bearer ") ? token.substring(7) : token;

    if (jwt == null || jwt.isBlank() || !jwtService.isTokenValid(jwt)) {
      return new TokenValidationResponse(false, null, null, null);
    }

    return new TokenValidationResponse(
        true,
        jwtService.extractUserId(jwt),
        jwtService.extractEmail(jwt),
        jwtService.extractRole(jwt));
  }

  public RefreshTokenResponse refreshToken(String refreshToken) {

    RefreshToken stored =
        refreshTokenRepository
            .findByToken(refreshToken)
            .orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

    if (stored.getStatus() == RefreshToken.RevokedStatus.REVOKED) {
      throw new IllegalArgumentException("Refresh token has been revoked");
    }

    if (stored.getExpiryDate().isBefore(Instant.now())) {
      throw new IllegalArgumentException("Refresh token has expired");
    }

    User user =
        userRepository
            .findById(java.util.UUID.fromString(stored.getUserId()))
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

    // Rotate: revoke old, issue new
    stored.setStatus(RefreshToken.RevokedStatus.REVOKED);
    refreshTokenRepository.save(stored);

    return createAuthResponseWithRefresh(user);
  }

  public void logout(String authorization) {

    String jwt = authorization != null && authorization.startsWith("Bearer ")
        ? authorization.substring(7) : authorization;

    if (jwt != null && jwtService.isTokenValid(jwt)) {
      String userId = jwtService.extractUserId(jwt);
      refreshTokenRepository.revokeAllByUserId(userId);
    }
  }

  public void resetPassword(String email, String newPassword) {

    String normalizedEmail = email.trim().toLowerCase();

    User user =
        userRepository
            .findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new IllegalArgumentException("No user found with this email"));

    user.setPassword(passwordEncoder.encode(newPassword));
    userRepository.save(user);
  }

  private AuthResponse createAuthResponse(User user) {

    String accessToken = jwtService.generateAccessToken(user);

    String refreshToken = createAndSaveRefreshToken(user);

    return AuthResponse.from(
        accessToken, refreshToken, jwtService.getAccessExpiration() / 1000, user);
  }

  private RefreshTokenResponse createAuthResponseWithRefresh(User user) {

    String accessToken = jwtService.generateAccessToken(user);

    String refreshToken = createAndSaveRefreshToken(user);

    return new RefreshTokenResponse(
        accessToken, refreshToken, "Bearer", jwtService.getAccessExpiration() / 1000);
  }

  private String createAndSaveRefreshToken(User user) {

    String token = UUID.randomUUID().toString();

    RefreshToken refreshToken = new RefreshToken();
    refreshToken.setUserId(user.getId().toString());
    refreshToken.setToken(token);
    refreshToken.setExpiryDate(Instant.now().plusSeconds(604800)); // 7 days
    refreshTokenRepository.save(refreshToken);

    return token;
  }
}
