package com.shopora.user.security;

import com.shopora.user.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  private final SecretKey key;
  private final long accessExpiration;

  public JwtService(
      @Value("${app.jwt.secret}") String secret,
      @Value("${app.jwt.access-expiration}") long accessExpiration) {
    this.key = Keys.hmacShaKeyFor(java.util.Base64.getDecoder().decode(secret));
    this.accessExpiration = accessExpiration;
  }

  public String generateAccessToken(User user) {

    Date now = new Date();

    return Jwts.builder()
        .subject(user.getId().toString())
        .claim("email", user.getEmail())
        .claim("role", user.getRole().name())
        .issuedAt(now)
        .expiration(new Date(now.getTime() + accessExpiration))
        .id(UUID.randomUUID().toString())
        .signWith(key)
        .compact();
  }

  public String extractUserId(String token) {

    return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
  }

  public String extractEmail(String token) {

    return Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload()
        .get("email", String.class);
  }

  public String extractRole(String token) {

    return Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload()
        .get("role", String.class);
  }

  public boolean isTokenValid(String token) {

    try {
      Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
      return true;
    } catch (Exception ex) {
      return false;
    }
  }

  public long getAccessExpiration() {
    return accessExpiration;
  }
}
