package com.shopora.catalog.product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductRepository
    extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

  Optional<Product> findBySku(String sku);

  List<Product> findByIdIn(Collection<Long> ids);

  List<Product> findByIdInAndActiveTrue(Collection<Long> ids);
}