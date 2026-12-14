package com.onboarding.account.repository;

import com.onboarding.account.model.FundingSource;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FundingSourceRepository extends JpaRepository<FundingSource, UUID> {
  List<FundingSource> findByApplicationIdOrderBySuppliedAtAsc(UUID applicationId);
}
