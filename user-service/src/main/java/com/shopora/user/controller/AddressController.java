package com.shopora.user.controller;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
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

import com.shopora.user.dto.AddressRequest;
import com.shopora.user.dto.AddressResponse;
import com.shopora.user.entity.Address;
import com.shopora.user.repository.AddressRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping({
  "/api/v1/auth/addresses",
  "/api/addresses"
})
public class AddressController {
  private static final Logger log = LoggerFactory.getLogger(AddressController.class);


  private final AddressRepository addressRepository;

  public AddressController(AddressRepository addressRepository) {
    this.addressRepository = addressRepository;
    log.info("AddressController initialized");
  }

  @GetMapping
  public List<AddressResponse> list(Authentication authentication) {
    UUID userId = authenticatedUserId(authentication);
    log.info("AddressController.list called userId={}", userId);
    List<AddressResponse> addresses = addressRepository.findAllByUserIdOrderByCreatedAtDesc(userId)
        .stream()
        .map(this::toResponse)
        .toList();
    log.info("AddressController.list completed userId={} count={}", userId, addresses.size());
    return addresses;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public AddressResponse create(
      Authentication authentication,
      @Valid @RequestBody AddressRequest request) {

    UUID userId = authenticatedUserId(authentication);
    log.info("AddressController.create called userId={} isDefault={}", userId, request.isDefault());

    if (request.isDefault()) {
      clearDefaultAddress(userId);
    }

    Address address = new Address(
        userId,
        request.fullName(),
        request.email(),
        request.phone(),
        request.address(),
        request.city(),
        request.state(),
        request.pincode(),
        request.isDefault());

    Address saved = addressRepository.save(address);
    log.info("AddressController.create completed addressId={} userId={} isDefault={}",
        saved.getId(), userId, request.isDefault());
    return toResponse(saved);
  }

  @PutMapping("/{id}")
  @Transactional
  public AddressResponse update(
      Authentication authentication,
      @PathVariable UUID id,
      @Valid @RequestBody AddressRequest request) {

    UUID userId = authenticatedUserId(authentication);
    log.info("AddressController.update called addressId={} userId={} isDefault={}", id, userId, request.isDefault());

    Address address = addressRepository.findByIdAndUserId(id, userId)
        .orElseThrow(() -> {
          log.warn("AddressController.update rejected: address not found addressId={} userId={}", id, userId);
          return new ResponseStatusException(
              HttpStatus.NOT_FOUND,
              "Address not found");
        });

    if (request.isDefault()) {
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
        request.isDefault());

    Address saved = addressRepository.save(address);
    log.info("AddressController.update completed addressId={} userId={}", id, userId);
    return toResponse(saved);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Transactional
  public void delete(
      Authentication authentication,
      @PathVariable UUID id) {

    UUID userId = authenticatedUserId(authentication);
    log.info("AddressController.delete called addressId={} userId={}", id, userId);

    if (!addressRepository.existsByIdAndUserId(id, userId)) {
      log.warn("AddressController.delete rejected: address not found addressId={} userId={}", id, userId);
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Address not found");
    }

    addressRepository.deleteByIdAndUserId(id, userId);
    log.info("AddressController.delete completed addressId={} userId={}", id, userId);
  }

  private void clearDefaultAddress(UUID userId) {
    log.debug("AddressController.clearDefaultAddress called userId={}", userId);
    addressRepository.findByUserIdAndDefaultAddressTrue(userId)
        .ifPresent(existing -> {
          existing.setDefaultAddress(false);
          addressRepository.save(existing);
          log.debug("AddressController.clearDefaultAddress cleared addressId={} userId={}",
              existing.getId(), userId);
        });
  }

  private UUID authenticatedUserId(Authentication authentication) {
    if (authentication == null || authentication.getName() == null) {
      log.warn("AddressController.authenticatedUserId rejected: missing authentication");
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Authentication is required");
    }

    try {
      return UUID.fromString(authentication.getName());
    } catch (IllegalArgumentException exception) {
      log.warn("AddressController.authenticatedUserId rejected: invalid user id name={}",
          authentication.getName());
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Invalid authenticated user");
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