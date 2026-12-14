package com.onboarding.account.repository;

import com.onboarding.account.model.Declaration;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeclarationRepository extends JpaRepository<Declaration, UUID> {
  List<Declaration> findByApplicationIdOrderByDeclarationTypeAsc(UUID applicationId);

  void deleteByApplicationId(UUID applicationId);
}
