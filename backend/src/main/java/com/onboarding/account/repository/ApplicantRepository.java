package com.onboarding.account.repository;

import com.onboarding.account.model.Applicant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicantRepository extends JpaRepository<Applicant, UUID> {
  Optional<Applicant> findByEmail(String email);
}
