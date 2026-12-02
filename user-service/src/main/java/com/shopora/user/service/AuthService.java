package com.shopora.user.service;

import java.time.Instant;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
  private static final Logger log = LoggerFactory.getLogger(AuthService.class);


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
    log.info("AuthService initialized");
  }

  public AuthResponse register(RegisterRequest request) {

    String email = request.email().trim().toLowerCase();
    log.info("AuthService.register called email={}", email);

    if (userRepository.existsByEmailIgnoreCase(email)) {
      log.warn("AuthService.register rejected: email already exists email={}", email);
      throw new IllegalArgumentException("An account with this email already exists");
    }

    User user = new User();

    user.setName(request.name().trim());
    user.setEmail(email);
    user.setPassword(passwordEncoder.encode(request.password()));
    user.setRole(Role.CUSTOMER);

    userRepository.save(user);
    log.info("AuthService.register completed userId={} email={}", user.getId(), email);

    return createAuthResponse(user);
  }

  public AuthResponse login(LoginRequest request) {

    String email = request.email().trim().toLowerCase();
    log.info("AuthService.login called email={}", email);

    User user =
        userRepository
            .findByEmailIgnoreCase(email)
            .orElseThrow(() -> {
              log.warn("AuthService.login rejected: user not found email={}", email);
              return new IllegalArgumentException("Invalid email or password");
            });

    if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPassword())) {
      log.warn("AuthService.login rejected: invalid credentials email={}", email);
      throw new IllegalArgumentException("Invalid email or password");
    }

    log.info("AuthService.login completed userId={} email={}", user.getId(), email);
    return createAuthResponse(user);
  }

  public TokenValidationResponse validateToken(String token) {

    String jwt = token != null && token.startsWith("Bearer ") ? token.substring(7) : token;
    log.debug("AuthService.validateToken called");

    if (jwt == null || jwt.isBlank() || !jwtService.isTokenValid(jwt)) {
      log.warn("AuthService.validateToken rejected: invalid or blank token");
      return new TokenValidationResponse(false, null, null, null);
    }

    log.info("AuthService.validateToken completed userId={} email={}",
        jwtService.extractUserId(jwt), jwtService.extractEmail(jwt));
    return new TokenValidationResponse(
        true,
        jwtService.extractUserId(jwt),
        jwtService.extractEmail(jwt),
        jwtService.extractRole(jwt));
  }

  public RefreshTokenResponse refreshToken(String refreshToken) {

    log.info("AuthService.refreshToken called");

    RefreshToken stored =
        refreshTokenRepository
            .findByToken(refreshToken)
            .orElseThrow(() -> {
              log.warn("AuthService.refreshToken rejected: invalid refresh token");
              return new IllegalArgumentException("Invalid refresh token");
            });

    if (stored.getStatus() == RefreshToken.RevokedStatus.REVOKED) {
      log.warn("AuthService.refreshToken rejected: token revoked userId={}", stored.getUserId());
      throw new IllegalArgumentException("Refresh token has been revoked");
    }

    if (stored.getExpiryDate().isBefore(Instant.now())) {
      log.warn("AuthService.refreshToken rejected: token expired userId={}", stored.getUserId());
      throw new IllegalArgumentException("Refresh token has expired");
    }

    User user =
        userRepository
            .findById(java.util.UUID.fromString(stored.getUserId()))
            .orElseThrow(() -> {
              log.warn("AuthService.refreshToken rejected: user not found userId={}",
                  stored.getUserId());
              return new IllegalArgumentException("User not found");
            });

    // Rotate: revoke old, issue new
    stored.setStatus(RefreshToken.RevokedStatus.REVOKED);
    refreshTokenRepository.save(stored);
    log.info("AuthService.refreshToken completed userId={} tokenRotated=true", user.getId());

    return createAuthResponseWithRefresh(user);
  }

  public void logout(String authorization) {

    String jwt = authorization != null && authorization.startsWith("Bearer ")
        ? authorization.substring(7) : authorization;

    log.info("AuthService.logout called");

    if (jwt != null && jwtService.isTokenValid(jwt)) {
      String userId = jwtService.extractUserId(jwt);
      refreshTokenRepository.revokeAllByUserId(userId);
      log.info("AuthService.logout completed userId={}", userId);
    } else {
      log.warn("AuthService.logout rejected: invalid or missing token");
    }
  }

  public void resetPassword(String email, String newPassword) {

    String normalizedEmail = email.trim().toLowerCase();
    log.info("AuthService.resetPassword called email={}", normalizedEmail);

    User user =
        userRepository
            .findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> {
              log.warn("AuthService.resetPassword rejected: user not found email={}", normalizedEmail);
              return new IllegalArgumentException("No user found with this email");
            });

    user.setPassword(passwordEncoder.encode(newPassword));
    userRepository.save(user);
    log.info("AuthService.resetPassword completed userId={} email={}", user.getId(), normalizedEmail);
  }

  private AuthResponse createAuthResponse(User user) {

    String accessToken = jwtService.generateAccessToken(user);

    String refreshToken = createAndSaveRefreshToken(user);

    log.debug("AuthService.createAuthResponse userId={}", user.getId());
    return AuthResponse.from(
        accessToken, refreshToken, jwtService.getAccessExpiration() / 1000, user);
  }

  private RefreshTokenResponse createAuthResponseWithRefresh(User user) {

    String accessToken = jwtService.generateAccessToken(user);

    String refreshToken = createAndSaveRefreshToken(user);

    log.debug("AuthService.createAuthResponseWithRefresh userId={}", user.getId());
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

    log.debug("AuthService.createAndSaveRefreshToken userId={} tokenId={}", user.getId(), token);
    return token;
  }
}
