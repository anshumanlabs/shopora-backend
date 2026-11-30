package com.shopora.catalog.product;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerRepository extends JpaRepository<Seller, Long> {
  Optional<Seller> findBySellerId(String sellerId);
}
