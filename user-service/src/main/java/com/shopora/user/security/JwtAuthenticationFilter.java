package com.shopora.user.security;

import com.shopora.user.repository.TokenBlacklistRepository;
import com.shopora.user.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class JwtAuthenticationFilter extends OncePerRequestFilter {
  private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

  private final JwtService jwtService;
  private final UserRepository userRepository;
  private final TokenBlacklistRepository tokenBlacklistRepository;

  public JwtAuthenticationFilter(
      JwtService jwtService,
      UserRepository userRepository,
      TokenBlacklistRepository tokenBlacklistRepository) {
    this.jwtService = jwtService;
    this.userRepository = userRepository;
    this.tokenBlacklistRepository = tokenBlacklistRepository;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {

    String header = request.getHeader("Authorization");
    String path = request.getRequestURI();

    String token = null;
    if (header != null && header.startsWith("Bearer ")) {
      token = header.substring(7);
    } else {
      Cookie[] cookies = request.getCookies();
      if (cookies != null) {
        for (Cookie cookie : cookies) {
          if ("shopora_access_token".equals(cookie.getName())) {
            token = cookie.getValue();
            break;
          }
        }
      }
    }

    if (token != null) {
      log.debug("JwtAuthenticationFilter processing token for path={}", path);

      try {
        String userId = jwtService.extractUserId(token);

        if (tokenBlacklistRepository.findByJti(jwtService.extractJti(token)).isPresent()) {
          log.warn("JwtAuthenticationFilter blacklisted token for path={}", path);
          SecurityContextHolder.clearContext();
          chain.doFilter(request, response);
          return;
        }

        userRepository
            .findById(UUID.fromString(userId))
            .filter(user -> user.isEnabled())
            .ifPresent(
                user -> {
                  log.info("JwtAuthenticationFilter authenticated userId={} path={}", userId, path);
                  var authentication =
                      new UsernamePasswordAuthenticationToken(
                          user.getId().toString(),
                          null,
                          List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));

                  SecurityContextHolder.getContext().setAuthentication(authentication);
                });

      } catch (JwtException | IllegalArgumentException ex) {
        log.warn(
            "JwtAuthenticationFilter token validation failed path={} error={}",
            path,
            ex.getMessage());
        SecurityContextHolder.clearContext();
      }
    } else {
      log.debug("JwtAuthenticationFilter no bearer token for path={}", path);
    }

    chain.doFilter(request, response);
  }
}
