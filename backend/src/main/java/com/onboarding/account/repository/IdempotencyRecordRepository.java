package com.onboarding.account.repository;

import com.onboarding.account.model.IdempotencyRecord;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, UUID> {
  Optional<IdempotencyRecord> findByOperationNameAndPrincipalReferenceAndIdempotencyKey(
      String operationName, String principalReference, String idempotencyKey);
}
