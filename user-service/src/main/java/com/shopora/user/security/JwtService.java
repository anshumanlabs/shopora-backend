package com.shopora.user.security;

import com.shopora.user.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
  private static final Logger log = LoggerFactory.getLogger(JwtService.class);

  private final SecretKey key;
  private final long accessExpiration;

  public JwtService(
      @Value("${app.jwt.secret}") String secret,
      @Value("${app.jwt.access-expiration}") long accessExpiration) {
    this.key = Keys.hmacShaKeyFor(java.util.Base64.getDecoder().decode(secret));
    this.accessExpiration = accessExpiration;
    log.info("JwtService initialized accessExpiration={}ms", accessExpiration);
  }

  public String generateAccessToken(User user) {

    log.debug("JwtService.generateAccessToken called userId={}", user.getId());

    Date now = new Date();

    String token =
        Jwts.builder()
            .subject(user.getId().toString())
            .claim("email", user.getEmail())
            .claim("role", user.getRole().name())
            .issuedAt(now)
            .expiration(new Date(now.getTime() + accessExpiration))
            .id(UUID.randomUUID().toString())
            .signWith(key)
            .compact();

    log.info("JwtService.generateAccessToken completed userId={}", user.getId());
    return token;
  }

  public String extractUserId(String token) {

    log.debug("JwtService.extractUserId called");
    String userId =
        Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
    log.debug("JwtService.extractUserId completed userId={}", userId);
    return userId;
  }

  public String extractEmail(String token) {

    log.debug("JwtService.extractEmail called");
    String email =
        Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .get("email", String.class);
    log.debug("JwtService.extractEmail completed email={}", email);
    return email;
  }

  public String extractRole(String token) {

    log.debug("AuthService.extractRole called");
    String role =
        Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .get("role", String.class);
    log.debug("AuthService.extractRole completed role={}", role);
    return role;
  }

  public String extractJti(String token) {

    log.debug("JwtService.extractJti called");
    String jti =
        Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getId();
    log.debug("JwtService.extractJti completed jti={}", jti);
    return jti;
  }

  public Instant extractExpiration(String token) {

    log.debug("JwtService.extractExpiration called");
    Instant exp =
        Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .getPayload()
            .getExpiration()
            .toInstant();
    log.debug("JwtService.extractExpiration completed exp={}", exp);
    return exp;
  }

  public boolean isTokenValid(String token) {

    log.debug("JwtService.isTokenValid called");
    try {
      Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
      log.debug("JwtService.isTokenValid completed valid=true");
      return true;
    } catch (Exception ex) {
      log.warn("JwtService.isTokenValid completed valid=false error={}", ex.getMessage());
      return false;
    }
  }

  public long getAccessExpiration() {
    return accessExpiration;
  }
}
