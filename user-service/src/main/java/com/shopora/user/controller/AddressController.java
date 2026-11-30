package com.shopora.user.controller;

import java.util.List;
import java.util.UUID;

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

  private final AddressRepository addressRepository;

  public AddressController(AddressRepository addressRepository) {
    this.addressRepository = addressRepository;
  }

  @GetMapping
  public List<AddressResponse> list(Authentication authentication) {
    UUID userId = authenticatedUserId(authentication);

    return addressRepository.findAllByUserIdOrderByCreatedAtDesc(userId)
        .stream()
        .map(this::toResponse)
        .toList();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public AddressResponse create(
      Authentication authentication,
      @Valid @RequestBody AddressRequest request) {

    UUID userId = authenticatedUserId(authentication);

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

    return toResponse(addressRepository.save(address));
  }

  @PutMapping("/{id}")
  @Transactional
  public AddressResponse update(
      Authentication authentication,
      @PathVariable UUID id,
      @Valid @RequestBody AddressRequest request) {

    UUID userId = authenticatedUserId(authentication);

    Address address = addressRepository.findByIdAndUserId(id, userId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Address not found"));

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

    return toResponse(addressRepository.save(address));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @Transactional
  public void delete(
      Authentication authentication,
      @PathVariable UUID id) {

    UUID userId = authenticatedUserId(authentication);

    if (!addressRepository.existsByIdAndUserId(id, userId)) {
      throw new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "Address not found");
    }

    addressRepository.deleteByIdAndUserId(id, userId);
  }

  private void clearDefaultAddress(UUID userId) {
    addressRepository.findByUserIdAndDefaultAddressTrue(userId)
        .ifPresent(existing -> {
          existing.setDefaultAddress(false);
          addressRepository.save(existing);
        });
  }

  private UUID authenticatedUserId(Authentication authentication) {
    if (authentication == null || authentication.getName() == null) {
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Authentication is required");
    }

    try {
      return UUID.fromString(authentication.getName());
    } catch (IllegalArgumentException exception) {
      throw new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Invalid authenticated user");
    }
  }

  private AddressResponse toResponse(Address address) {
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