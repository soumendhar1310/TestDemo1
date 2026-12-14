package com.onboarding.account.repository;

import com.onboarding.account.model.AddressHistory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressHistoryRepository extends JpaRepository<AddressHistory, UUID> {
  List<AddressHistory> findByApplicantIdOrderByResidentFromDesc(UUID applicantId);

  void deleteByApplicantId(UUID applicantId);
}
