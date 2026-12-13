package com.shopora.user.controller;

import com.shopora.user.dto.AddressRequest;
import com.shopora.user.dto.AddressResponse;
import com.shopora.user.entity.Address;
import com.shopora.user.repository.AddressRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Tag(name = "User Addresses", description = "Address list, create, update, and delete operations")
@RestController
@RequestMapping(
    value = {"/api/v1/auth/addresses", "/api/addresses"},
    produces = MediaType.APPLICATION_JSON_VALUE)
public class AddressController {
  private static final Logger log = LoggerFactory.getLogger(AddressController.class);

  private final AddressRepository addressRepository;

  public AddressController(AddressRepository addressRepository) {
    this.addressRepository = addressRepository;
    log.info("AddressController initialized");
  }

  @Operation(
      summary = "List user addresses",
      description =
          "Returns all addresses belonging to the authenticated user, ordered by creation date.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "List of addresses",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                array =
                    @io.swagger.v3.oas.annotations.media.ArraySchema(
                        schema = @Schema(implementation = AddressResponse.class)))),
    @ApiResponse(responseCode = "401", description = "Authentication required")
  })
  @GetMapping
  public List<AddressResponse> list(Authentication authentication) {
    UUID userId = authenticatedUserId(authentication);
    log.info("AddressController.list called userId={}", userId);
    List<AddressResponse> addresses =
        addressRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(this::toResponse)
            .toList();
    log.info("AddressController.list completed userId={} count={}", userId, addresses.size());
    return addresses;
  }

  @Operation(
      summary = "Create user address",
      description =
          "Creates a new address for the authenticated user. If marked as default, "
              + "clears any existing default address for the user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "201",
        description = "Address created",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = AddressResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "400", description = "Validation failed")
  })
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public AddressResponse create(
      Authentication authentication,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Address creation request",
              required = true,
              schema = @Schema(implementation = AddressRequest.class))
          @Valid
          @RequestBody
          AddressRequest request) {

    UUID userId = authenticatedUserId(authentication);
    log.info("AddressController.create called userId={} isDefault={}", userId, request.isDefault());

    boolean hasAddresses = !addressRepository.findAllByUserIdOrderByCreatedAtDesc(userId).isEmpty();
    boolean isDefault = request.isDefault() || !hasAddresses;

    if (isDefault) {
      clearDefaultAddress(userId);
    }

    Address address =
        new Address(
            userId,
            request.fullName(),
            request.email(),
            request.phone(),
            request.address(),
            request.city(),
            request.state(),
            request.pincode(),
            isDefault);

    Address saved = addressRepository.save(address);
    log.info(
        "AddressController.create completed addressId={} userId={} isDefault={}",
        saved.getId(),
        userId,
        isDefault);
    return toResponse(saved);
  }

  @Operation(
      summary = "Update user address",
      description = "Updates an existing address owned by the authenticated user.")
  @ApiResponses({
    @ApiResponse(
        responseCode = "200",
        description = "Address updated",
        content =
            @io.swagger.v3.oas.annotations.media.Content(
                schema = @Schema(implementation = AddressResponse.class))),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Address not found"),
    @ApiResponse(responseCode = "400", description = "Validation failed")
  })
  @PutMapping("/{id}")
  @Transactional
  public AddressResponse update(
      Authentication authentication,
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Address ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @PathVariable
          UUID id,
      @Parameter(
              in = ParameterIn.DEFAULT,
              description = "Address update request",
              required = true,
              schema = @Schema(implementation = AddressRequest.class))
          @Valid
          @RequestBody
          AddressRequest request) {

    UUID userId = authenticatedUserId(authentication);
    log.info(
        "AddressController.update called addressId={} userId={} isDefault={}",
        id,
        userId,
        request.isDefault());

    Address address =
        addressRepository
            .findByIdAndUserId(id, userId)
            .orElseThrow(
                () -> {
                  log.warn(
                      "AddressController.update rejected: address not found addressId={} userId={}",
                      id,
                      userId);
                  return new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found");
                });

    boolean effectiveDefault = request.isDefault() || address.isDefaultAddress();

    if (effectiveDefault) {
      clearDefaultAddress(userId);
    }

    address.update(
        request.fullName(),
        request.email(),
        request.phone(),
        request.address(),
        request.city(),
        request.state(),
        request.pincode(),
        effectiveDefault);

    Address saved = addressRepository.save(address);
    log.info("AddressController.update completed addressId={} userId={}", id, userId);
    return toResponse(saved);
  }

  @Operation(
      summary = "Delete user address",
      description = "Deletes an address owned by the authenticated user.")
  @ApiResponses({
    @ApiResponse(responseCode = "204", description = "Address deleted"),
    @ApiResponse(responseCode = "401", description = "Authentication required"),
    @ApiResponse(responseCode = "404", description = "Address not found")
  })
  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Transactional
  public void delete(
      Authentication authentication,
      @Parameter(
              in = ParameterIn.PATH,
              name = "id",
              description = "Address ID",
              required = true,
              example = "550e8400-e29b-41d4-a716-446655440000")
          @PathVariable
          UUID id) {

    UUID userId = authenticatedUserId(authentication);
    log.info("AddressController.delete called addressId={} userId={}", id, userId);

    if (!addressRepository.existsByIdAndUserId(id, userId)) {
      log.warn(
          "AddressController.delete rejected: address not found addressId={} userId={}",
          id,
          userId);
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found");
    }

    Address deleted = addressRepository.findByIdAndUserId(id, userId).orElseThrow();
    boolean deletedDefault = deleted.isDefaultAddress();
    addressRepository.delete(deleted);

    if (deletedDefault) {
      addressRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
          .findFirst()
          .ifPresent(
              nextDefault -> {
                nextDefault.setDefaultAddress(true);
                addressRepository.save(nextDefault);
              });
    }
    log.info("AddressController.delete completed addressId={} userId={}", id, userId);
  }

  private void clearDefaultAddress(UUID userId) {
    log.debug("AddressController.clearDefaultAddress called userId={}", userId);
    addressRepository
        .findByUserIdAndDefaultAddressTrue(userId)
        .ifPresent(
            existing -> {
              existing.setDefaultAddress(false);
              addressRepository.save(existing);
              log.debug(
                  "AddressController.clearDefaultAddress cleared addressId={} userId={}",
                  existing.getId(),
                  userId);
            });
  }

  private UUID authenticatedUserId(Authentication authentication) {
    if (authentication == null || authentication.getName() == null) {
      log.warn("AddressController.authenticatedUserId rejected: missing authentication");
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }

    try {
      return UUID.fromString(authentication.getName());
    } catch (IllegalArgumentException exception) {
      log.warn(
          "AddressController.authenticatedUserId rejected: invalid user id name={}",
          authentication.getName());
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authenticated user");
    }
  }

  private AddressResponse toResponse(Address address) {
    log.debug("AddressController.toResponse converting addressId={}", address.getId());
    return new AddressResponse(
        address.getId().toString(),
        address.getFullName(),
        address.getEmail(),
        address.getPhone(),
        address.getAddress(),
        address.getCity(),
        address.getState(),
        address.getPincode(),
        address.isDefaultAddress(),
        address.getCreatedAt());
  }
}
