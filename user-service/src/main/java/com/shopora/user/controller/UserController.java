package com.shopora.user.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.shopora.user.dto.UpdateProfileRequest;
import com.shopora.user.dto.UserResponse;
import com.shopora.user.entity.User;
import com.shopora.user.repository.UserRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping({
  "/api/v1/auth",
  "/api/users"
})
public class UserController {

  private final UserRepository userRepository;

  public UserController(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @GetMapping("/profile")
  public UserResponse getProfile(Authentication authentication) {
    User user = findAuthenticatedUser(authentication);
    return toResponse(user);
  }

  @PutMapping("/profile")
  @Transactional
  public UserResponse updateProfile(
      Authentication authentication,
      @Valid @RequestBody UpdateProfileRequest request) {

    User user = findAuthenticatedUser(authentication);

    userRepository.findByEmailIgnoreCase(request.email())
        .filter(existing -> !existing.getId().equals(user.getId()))
        .ifPresent(existing -> {
          throw new ResponseStatusException(
              HttpStatus.CONFLICT,
              "Email address is already in use");
        });

    user.setName(request.name().trim());
    user.setEmail(request.email().trim().toLowerCase());

    return toResponse(userRepository.save(user));
  }

  private User findAuthenticatedUser(Authentication authentication) {
    if (authentication == null || authentication.getName() == null) {
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Authentication is required");
    }

    UUID userId;

    try {
      userId = UUID.fromString(authentication.getName());
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Invalid authenticated user");
    }

    return userRepository.findById(userId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "User profile not found"));
  }

  private UserResponse toResponse(User user) {
    return new UserResponse(
        user.getId().toString(),
        user.getName(),
        user.getEmail(),
        user.getRole().name());
  }
}