package com.onboarding.account.service;

import com.onboarding.account.dto.people.ApplicantResponse;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.mapper.ApplicantMapper;
import com.onboarding.account.model.Applicant;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.AuthSessionRepository;
import com.onboarding.account.repository.UserCredentialRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ApplicantService {

  private final ApplicantRepository applicants;
  private final UserCredentialRepository credentials;
  private final AuthSessionRepository sessions;
  private final Clock clock;

  public ApplicantService(ApplicantRepository applicants, UserCredentialRepository credentials,
      AuthSessionRepository sessions, Clock clock) {
    this.applicants = applicants;
    this.credentials = credentials;
    this.sessions = sessions;
    this.clock = clock;
  }

  public ApplicantResponse get(UUID id) {
    return applicants.findById(id).map(ApplicantMapper::toResponse)
        .orElseThrow(() -> new NotFoundException("Applicant not found"));
  }

  public Optional<UUID> findIdByEmail(String email) {
    return applicants.findByEmail(email).map(Applicant::getId);
  }

  @Transactional
  public UUID create(String givenName, String familyName, String email, String phone) {
    return applicants.save(new Applicant(UUID.randomUUID(), givenName, familyName, email, phone)).getId();
  }

  /** Right to erasure: clears identifying fields, disables the sign-in and revokes its sessions. */
  @Transactional
  public void erase(UUID id) {
    Applicant applicant = applicants.findById(id).orElseThrow(() -> new NotFoundException("Applicant not found"));
    applicant.anonymise();
    credentials.findByApplicantId(id).ifPresent(c -> {
      c.disable();
      sessions.revokeAllForUser(c.getId(), Instant.now(clock));
    });
  }
}
