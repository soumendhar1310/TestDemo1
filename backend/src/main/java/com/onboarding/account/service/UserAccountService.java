package com.onboarding.account.service;

import com.onboarding.account.dto.auth.PrincipalResponse;
import com.onboarding.account.model.OnboardingAnalyst;
import com.onboarding.account.model.PrincipalType;
import com.onboarding.account.model.UserCredential;
import com.onboarding.account.repository.AnalystRoleAssignmentRepository;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.OnboardingAnalystRepository;
import com.onboarding.account.repository.UserCredentialRepository;
import com.onboarding.account.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Credentials and the principals (applicant or analyst) behind them. */
@Service
@Transactional(readOnly = true)
public class UserAccountService {

  public static final String APPLICANT_ROLE = "APPLICANT";

  private final UserCredentialRepository credentials;
  private final ApplicantRepository applicants;
  private final OnboardingAnalystRepository analysts;
  private final AnalystRoleAssignmentRepository assignments;
  private final PasswordEncoder encoder;
  private final Clock clock;

  public UserAccountService(UserCredentialRepository credentials, ApplicantRepository applicants,
      OnboardingAnalystRepository analysts, AnalystRoleAssignmentRepository assignments, PasswordEncoder encoder,
      Clock clock) {
    this.credentials = credentials;
    this.applicants = applicants;
    this.analysts = analysts;
    this.assignments = assignments;
    this.encoder = encoder;
    this.clock = clock;
  }

  public Optional<UserCredential> findByLoginName(String loginName) {
    return credentials.findByLoginName(loginName);
  }

  public boolean loginExists(String loginName) {
    return credentials.findByLoginName(loginName).isPresent();
  }

  public String encode(String rawPassword) {
    return encoder.encode(rawPassword);
  }

  public boolean matches(String rawPassword, String hash) {
    return encoder.matches(rawPassword, hash);
  }

  @Transactional
  public UserCredential createApplicantLogin(String loginName, UUID applicantId, String rawPassword) {
    return credentials.save(
        UserCredential.forApplicant(UUID.randomUUID(), loginName, applicantId, encoder.encode(rawPassword)));
  }

  @Transactional
  public UserCredential createAnalystLogin(String loginName, UUID analystId, String rawPassword) {
    return credentials.save(
        UserCredential.forAnalyst(UUID.randomUUID(), loginName, analystId, encoder.encode(rawPassword)));
  }

  /** The caller as seen by controllers; empty when the credential is missing or not ACTIVE. */
  public Optional<CurrentUser> currentUser(UUID userId, UUID sessionId) {
    return credentials.findById(userId).filter(UserCredential::isActive)
        .map(c -> new CurrentUser(c.getId(), sessionId, c.getLoginName(), c.getPrincipalType().name(),
            principalId(c), rolesOf(c)));
  }

  public PrincipalResponse principal(CurrentUser user) {
    String display = user.loginName();
    UUID applicantId = null;
    UUID analystId = null;
    if (user.isAnalyst()) {
      analystId = user.principalId();
      display = analysts.findById(analystId).map(OnboardingAnalyst::getDisplayName).orElse(display);
    } else {
      applicantId = user.principalId();
      display = applicants.findById(applicantId)
          .map(a -> a.getGivenName() == null ? user.loginName() : a.getGivenName()).orElse(display);
    }
    return new PrincipalResponse(user.userId(), user.loginName(), user.principalType(), display, applicantId,
        analystId, List.copyOf(new java.util.TreeSet<>(user.roles())));
  }

  private UUID principalId(UserCredential c) {
    return c.getPrincipalType() == PrincipalType.ANALYST ? c.getAnalystId() : c.getApplicantId();
  }

  private Set<String> rolesOf(UserCredential c) {
    Set<String> roles = new HashSet<>();
    if (c.getPrincipalType() == PrincipalType.APPLICANT) {
      roles.add(APPLICANT_ROLE);
    } else {
      Instant now = Instant.now(clock);
      assignments.findActive(c.getAnalystId(), now).forEach(a -> roles.add(a.getRoleName()));
    }
    return Set.copyOf(roles);
  }
}
