package com.onboarding.account.repository;

import com.onboarding.account.model.Product;
import com.onboarding.account.model.ProductType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, UUID> {
  Optional<Product> findByProductCode(String productCode);

  Page<Product> findByActiveTrue(Pageable pageable);

  Page<Product> findByActiveTrueAndProductType(ProductType type, Pageable pageable);

  List<Product> findByActiveTrueAndIdIn(Collection<UUID> ids);

  List<Product> findByActiveTrueAndProductType(ProductType type);
}
