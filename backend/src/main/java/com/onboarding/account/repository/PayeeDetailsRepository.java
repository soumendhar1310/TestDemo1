package com.onboarding.account.repository;

import com.onboarding.account.model.PayeeDetails;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayeeDetailsRepository extends JpaRepository<PayeeDetails, UUID> {
  List<PayeeDetails> findByApplicationIdOrderBySuppliedAtAsc(UUID applicationId);

  List<PayeeDetails> findByApplicationIdAndIdIn(UUID applicationId, Collection<UUID> ids);
}
