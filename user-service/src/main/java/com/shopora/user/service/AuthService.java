package com.shopora.user.service;

import com.shopora.user.dto.AuthResponse;
import com.shopora.user.dto.LoginRequest;
import com.shopora.user.dto.RefreshTokenResponse;
import com.shopora.user.dto.RegisterRequest;
import com.shopora.user.dto.TokenValidationResponse;
import com.shopora.user.entity.RefreshToken;
import com.shopora.user.entity.Role;
import com.shopora.user.entity.TokenBlacklist;
import com.shopora.user.entity.User;
import com.shopora.user.exception.InvalidRefreshTokenException;
import com.shopora.user.repository.RefreshTokenRepository;
import com.shopora.user.repository.TokenBlacklistRepository;
import com.shopora.user.repository.UserRepository;
import com.shopora.user.security.JwtService;
import com.shopora.user.security.PasswordEncryptionService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {
  private static final Logger log = LoggerFactory.getLogger(AuthService.class);

  private static final int MAX_ACTIVE_REFRESH_TOKENS_PER_USER = 5;

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final PasswordEncryptionService passwordEncryptionService;
  private final RefreshTokenRepository refreshTokenRepository;
  private final TokenBlacklistRepository tokenBlacklistRepository;

  public AuthService(
      UserRepository userRepository,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      PasswordEncryptionService passwordEncryptionService,
      RefreshTokenRepository refreshTokenRepository,
      TokenBlacklistRepository tokenBlacklistRepository) {

    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.passwordEncryptionService = passwordEncryptionService;
    this.refreshTokenRepository = refreshTokenRepository;
    this.tokenBlacklistRepository = tokenBlacklistRepository;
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
    String password = passwordEncryptionService.decryptPassword(request.password());
    validateNewPassword(password);
    user.setPassword(passwordEncoder.encode(password));
    user.setRole(Role.CUSTOMER);

    userRepository.save(user);
    log.info("AuthService.register completed userId={} email={}", user.getId(), email);

    return createAuthResponse(user, false);
  }

  public AuthResponse login(LoginRequest request) {

    String email = request.email().trim().toLowerCase();
    log.info("AuthService.login called email={}", email);

    User user =
        userRepository
            .findByEmailIgnoreCase(email)
            .orElseThrow(
                () -> {
                  log.warn("AuthService.login rejected: user not found email={}", email);
                  return new IllegalArgumentException("Invalid email or password");
                });

    String password = passwordEncryptionService.decryptPassword(request.password());
    if (!user.isEnabled() || !passwordEncoder.matches(password, user.getPassword())) {
      log.warn("AuthService.login rejected: invalid credentials email={}", email);
      throw new IllegalArgumentException("Invalid email or password");
    }

    log.info("AuthService.login completed userId={} email={}", user.getId(), email);
    return createAuthResponse(user, request.rememberMe());
  }

  public TokenValidationResponse validateToken(String token) {

    String jwt = token != null && token.startsWith("Bearer ") ? token.substring(7) : token;
    log.debug("AuthService.validateToken called");

    if (jwt == null || jwt.isBlank() || !jwtService.isTokenValid(jwt)) {
      log.warn("AuthService.validateToken rejected: invalid or blank token");
      return new TokenValidationResponse(false, null, null, null);
    }

    log.info(
        "AuthService.validateToken completed userId={} email={}",
        jwtService.extractUserId(jwt),
        jwtService.extractEmail(jwt));
    return new TokenValidationResponse(
        true,
        jwtService.extractUserId(jwt),
        jwtService.extractEmail(jwt),
        jwtService.extractRole(jwt));
  }

  public RefreshTokenResponse refreshToken(String refreshToken) {

    log.info("AuthService.refreshToken called");

    List<RefreshToken> activeTokens =
        refreshTokenRepository.findByStatusAndExpiryDateAfter(
            RefreshToken.RevokedStatus.ACTIVE, Instant.now());

    RefreshToken stored = null;
    for (RefreshToken candidate : activeTokens) {
      if (passwordEncoder.matches(refreshToken, candidate.getTokenHash())) {
        stored = candidate;
        break;
      }
    }

    if (stored == null) {
      log.warn("AuthService.refreshToken rejected: invalid refresh token");
      throw new InvalidRefreshTokenException("Invalid refresh token");
    }

    if (stored.getStatus() == RefreshToken.RevokedStatus.REVOKED) {
      log.warn(
          "AuthService.refreshToken rejected: reused revoked token userId={}", stored.getUserId());
      refreshTokenRepository.revokeAllByUserId(stored.getUserId());
      throw new InvalidRefreshTokenException("Refresh token has been revoked");
    }

    if (stored.getExpiryDate().isBefore(Instant.now())) {
      log.warn("AuthService.refreshToken rejected: token expired userId={}", stored.getUserId());
      throw new InvalidRefreshTokenException("Refresh token has expired");
    }

    String userId = stored.getUserId();
    User user =
        userRepository
            .findById(java.util.UUID.fromString(userId))
            .orElseThrow(
                () -> {
                  log.warn("AuthService.refreshToken rejected: user not found userId={}", userId);
                  return new InvalidRefreshTokenException("User not found");
                });

    if (!user.isEnabled()) {
      log.warn("AuthService.refreshToken rejected: user disabled userId={}", user.getId());
      refreshTokenRepository.revokeAllByUserId(user.getId().toString());
      throw new InvalidRefreshTokenException("User account is disabled");
    }

    // Rotate: revoke old, issue new
    stored.setStatus(RefreshToken.RevokedStatus.REVOKED);
    refreshTokenRepository.save(stored);
    log.info("AuthService.refreshToken completed userId={} tokenRotated=true", user.getId());

    return createAuthResponseWithRefresh(user, stored.isRememberMe());
  }

  public void logout(String authorization) {

    String jwt =
        authorization != null && authorization.startsWith("Bearer ")
            ? authorization.substring(7)
            : authorization;

    log.info("AuthService.logout called");

    if (jwt != null && jwtService.isTokenValid(jwt)) {
      String userId = jwtService.extractUserId(jwt);
      String jti = jwtService.extractJti(jwt);
      TokenBlacklist blacklistEntry = new TokenBlacklist();
      blacklistEntry.setJti(jti);
      blacklistEntry.setExpiryDate(jwtService.extractExpiration(jwt));
      tokenBlacklistRepository.save(blacklistEntry);
      refreshTokenRepository.revokeAllByUserId(userId);
      log.info("AuthService.logout completed userId={} jtiBlacklisted={}", userId, jti);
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
            .orElseThrow(
                () -> {
                  log.warn(
                      "AuthService.resetPassword rejected: user not found email={}",
                      normalizedEmail);
                  return new IllegalArgumentException("No user found with this email");
                });

    String password = passwordEncryptionService.decryptPassword(newPassword);
    validateNewPassword(password);
    user.setPassword(passwordEncoder.encode(password));
    userRepository.save(user);
    log.info(
        "AuthService.resetPassword completed userId={} email={}", user.getId(), normalizedEmail);
  }

  private AuthResponse createAuthResponse(User user, boolean rememberMe) {

    String accessToken = jwtService.generateAccessToken(user);

    String refreshToken = createAndSaveRefreshToken(user, rememberMe);

    long refreshTtlSeconds = rememberMe ? 7L * 24 * 60 * 60 : 24L * 60 * 60;

    log.debug("AuthService.createAuthResponse userId={}", user.getId());
    return AuthResponse.from(
        accessToken,
        refreshToken,
        jwtService.getAccessExpiration() / 1000,
        refreshTtlSeconds,
        user);
  }

  private RefreshTokenResponse createAuthResponseWithRefresh(User user, boolean rememberMe) {

    String accessToken = jwtService.generateAccessToken(user);

    String refreshToken = createAndSaveRefreshToken(user, rememberMe);

    long refreshTtlSeconds = rememberMe ? 7L * 24 * 60 * 60 : 24L * 60 * 60;

    log.debug("AuthService.createAuthResponseWithRefresh userId={}", user.getId());
    return new RefreshTokenResponse(
        accessToken,
        refreshToken,
        "Bearer",
        jwtService.getAccessExpiration() / 1000,
        refreshTtlSeconds);
  }

  private String createAndSaveRefreshToken(User user, boolean rememberMe) {

    String token = UUID.randomUUID().toString();
    String tokenHash = passwordEncoder.encode(token);

    long ttlSeconds = rememberMe ? 7L * 24 * 60 * 60 : 24L * 60 * 60;

    RefreshToken refreshToken = new RefreshToken();
    refreshToken.setUserId(user.getId().toString());
    refreshToken.setTokenHash(tokenHash);
    refreshToken.setRememberMe(rememberMe);
    refreshToken.setExpiryDate(Instant.now().plusSeconds(ttlSeconds));
    refreshTokenRepository.save(refreshToken);

    enforceMaxActiveRefreshTokens(user.getId().toString());

    log.debug(
        "AuthService.createAndSaveRefreshToken userId={} rememberMe={}", user.getId(), rememberMe);
    return token;
  }

  private void enforceMaxActiveRefreshTokens(String userId) {
    List<RefreshToken> active =
        refreshTokenRepository.findByUserIdAndStatusAndExpiryDateAfter(
            userId, RefreshToken.RevokedStatus.ACTIVE, Instant.now());

    active.stream()
        .sorted((a, b) -> b.getExpiryDate().compareTo(a.getExpiryDate()))
        .skip(MAX_ACTIVE_REFRESH_TOKENS_PER_USER)
        .forEach(
            t -> {
              t.setStatus(RefreshToken.RevokedStatus.REVOKED);
              refreshTokenRepository.save(t);
            });
  }

  private void validateNewPassword(String password) {
    if (password.length() < 8
        || password.length() > 12
        || !password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")) {
      throw new IllegalArgumentException(
          "Password must be 8-12 characters and include an uppercase letter, lowercase letter, and number");
    }
  }
}
