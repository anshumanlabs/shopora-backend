package com.shopora.catalog.repository;

import com.shopora.catalog.product.Seller;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SellerRepository extends JpaRepository<Seller, Long> {
  Optional<Seller> findBySellerId(String sellerId);
}
