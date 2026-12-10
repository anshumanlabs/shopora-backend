package com.shopora.user.controller;

import com.shopora.user.dto.UpdateProfileRequest;
import com.shopora.user.dto.UserResponse;
import com.shopora.user.entity.User;
import com.shopora.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "User Profile", description = "User profile retrieval and update operations")
@RestController
@RequestMapping(
    value = {"/api/v1/auth", "/api/users"},
    produces = MediaType.APPLICATION_JSON_VALUE)
public class UserController {
  private static final Logger log = LoggerFactory.getLogger(UserController.class);

  private final UserRepository userRepository;

  public UserController(UserRepository userRepository) {
    this.userRepository = userRepository;
    log.info("UserController initialized");
  }

  @Operation(
      summary = "Get user profile",
      description = "Returns the profile of the authenticated user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "User profile returned",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = UserResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "User profile not found")
  })
  @GetMapping("/profile")
  public UserResponse getProfile(Authentication authentication) {
    String userId = authentication != null ? authentication.getName() : null;
    log.info("UserController.getProfile called userId={}", userId);
    User user = findAuthenticatedUser(authentication);
    log.info("UserController.getProfile completed userId={}", user.getId());
    return toResponse(user);
  }

  @Operation(
      summary = "Update user profile",
      description = "Updates the name and email of the authenticated user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Profile updated",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = UserResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "User profile not found"),
    @ApiResponse(responseCode = "409", description = "Email already in use")
  })
  @PutMapping("/profile")
  @Transactional
  public UserResponse updateProfile(
      Authentication authentication,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Profile update request",
              required = true,
              schema = @Schema(implementation = UpdateProfileRequest.class))
          @Valid
          @RequestBody
          UpdateProfileRequest request) {

    String userId = authentication != null ? authentication.getName() : null;
    log.info(
        "UserController.updateProfile called userId={} email={} name={}",
        userId,
        request.email(),
        request.name());

    User user = findAuthenticatedUser(authentication);

    userRepository
        .findByEmailIgnoreCase(request.email())
        .filter(existing -> !existing.getId().equals(user.getId()))
        .ifPresent(
            existing -> {
              log.warn(
                  "UserController.updateProfile rejected: email already in use email={} userId={}",
                  request.email(),
                  userId);
              throw new ResponseStatusException(
                  HttpStatus.CONFLICT, "Email address is already in use");
            });

    user.setName(request.name().trim());
    user.setEmail(request.email().trim().toLowerCase());

    User saved = userRepository.save(user);
    log.info(
        "UserController.updateProfile completed userId={} email={}",
        saved.getId(),
        saved.getEmail());
    return toResponse(saved);
  }

  private User findAuthenticatedUser(Authentication authentication) {
    if (authentication == null || authentication.getName() == null) {
      log.warn("UserController.findAuthenticatedUser rejected: missing authentication");
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    UUID userId;

    try {
      userId = UUID.fromString(authentication.getName());
    } catch (IllegalArgumentException exception) {
      log.warn(
          "UserController.findAuthenticatedUser rejected: invalid user id name={}",
          authentication.getName());
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authenticated user");
    }

    return userRepository
        .findById(userId)
        .orElseThrow(
            () -> {
              log.warn(
                  "UserController.findAuthenticatedUser rejected: user not found userId={}",
                  userId);
              return new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found");
            });
  }

  private UserResponse toResponse(User user) {
    log.debug("UserController.toResponse converting userId={}", user.getId());
    return new UserResponse(
        user.getId().toString(), user.getName(), user.getEmail(), user.getRole().name());
  }
}
