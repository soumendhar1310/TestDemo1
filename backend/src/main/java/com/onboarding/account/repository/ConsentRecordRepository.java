package com.onboarding.account.repository;

import com.onboarding.account.model.ConsentRecord;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsentRecordRepository extends JpaRepository<ConsentRecord, UUID> {
  Optional<ConsentRecord> findByApplicationIdAndCurrentMarker(UUID applicationId, String marker);
}
