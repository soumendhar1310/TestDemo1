package com.onboarding.account.repository;

import com.onboarding.account.model.UserCredential;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserCredentialRepository extends JpaRepository<UserCredential, UUID> {
  Optional<UserCredential> findByLoginName(String loginName);

  Optional<UserCredential> findByApplicantId(UUID applicantId);
}
