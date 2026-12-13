package com.shopora.user.repository;

import com.shopora.user.entity.Address;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, UUID> {

  List<Address> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

  Optional<Address> findByIdAndUserId(UUID id, UUID userId);

  Optional<Address> findByUserIdAndDefaultAddressTrue(UUID userId);

  boolean existsByIdAndUserId(UUID id, UUID userId);

  void deleteByIdAndUserId(UUID id, UUID userId);
}
