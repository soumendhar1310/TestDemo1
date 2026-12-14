package com.onboarding.account.repository;

import com.onboarding.account.model.PayeeLink;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayeeLinkRepository extends JpaRepository<PayeeLink, UUID> {
  List<PayeeLink> findByApplicationId(UUID applicationId);

  Optional<PayeeLink> findByPayeeId(UUID payeeId);
}
