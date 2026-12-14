package com.onboarding.account.repository;

import com.onboarding.account.model.AccountIdentifier;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountIdentifierRepository extends JpaRepository<AccountIdentifier, UUID> {
  List<AccountIdentifier> findByAccountId(UUID accountId);
}
