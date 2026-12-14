package com.onboarding.account.service;

import com.onboarding.account.dto.application.RecordSupportNeedRequest;
import com.onboarding.account.dto.application.SupportNeedOutcome;
import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.mapper.ApplicationMapper;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.AuditOutcome;
import com.onboarding.account.model.AuditSeverity;
import com.onboarding.account.model.VulnerabilityMarker;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.security.CurrentUser;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records a consented support need. The marker needs explicit consent, is unique per category, never blocks or
 * expires the application and is never a decline reason.
 */
@Service
@Transactional(readOnly = true)
public class SupportNeedService {

  static final String ACTION = "SUPPORT_NEED_RECORDED";

  private final VulnerabilityMarkerRepository markers;
  private final ApplicationAccess access;
  private final AuditService audit;
  private final Clock clock;

  public SupportNeedService(VulnerabilityMarkerRepository markers, ApplicationAccess access, AuditService audit,
      Clock clock) {
    this.markers = markers;
    this.access = access;
    this.audit = audit;
    this.clock = clock;
  }

  @Transactional
  public SupportNeedOutcome record(UUID applicationId, CurrentUser user, RecordSupportNeedRequest request) {
    Application application = access.owned(applicationId, user);
    if (!Boolean.TRUE.equals(request.consented())) {
      throw new ValidationException("Consent is required to record a support need",
          List.of(new FieldViolation("consented", "REQUIRED", "Tick the box to agree before we record this")));
    }
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    String note = request.supportNeedNote() == null || request.supportNeedNote().isBlank() ? null
        : request.supportNeedNote().trim();
    Optional<VulnerabilityMarker> existing =
        markers.findByApplicationIdAndSupportNeedCategory(applicationId, request.supportNeedCategory());
    boolean created = existing.isEmpty();
    VulnerabilityMarker marker;
    if (created) {
      marker = markers.saveAndFlush(new VulnerabilityMarker(UUID.randomUUID(), application.getApplicantId(),
          applicationId, request.supportNeedCategory(), note, now));
    } else {
      marker = existing.get();
      if (marker.renew(note, now)) {
        marker = markers.saveAndFlush(marker);
      }
    }
    audit.record(ActorType.APPLICANT, user.principalId().toString(), ACTION, AuditSeverity.INFO,
        "vulnerability_marker", marker.getId().toString(), AuditOutcome.SUCCESS,
        "category " + request.supportNeedCategory());
    return new SupportNeedOutcome(ApplicationMapper.toMarker(marker), created);
  }
}
