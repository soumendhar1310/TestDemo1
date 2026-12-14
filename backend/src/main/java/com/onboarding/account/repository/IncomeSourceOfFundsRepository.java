package com.onboarding.account.repository;

import com.onboarding.account.model.IncomeSourceOfFunds;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IncomeSourceOfFundsRepository extends JpaRepository<IncomeSourceOfFunds, UUID> {
  List<IncomeSourceOfFunds> findByApplicationIdOrderByDeclaredAtDesc(UUID applicationId);

  void deleteByApplicationId(UUID applicationId);
}
