package com.onboarding.account.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.dto.terms.AcceptTermsRequest;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.ConsentChannel;
import com.onboarding.account.model.ConsentDisclosureEvidence;
import com.onboarding.account.model.ConsentRecord;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.ProductTermsDisclosure;
import com.onboarding.account.model.ProductTermsVersion;
import com.onboarding.account.repository.ConsentDisclosureEvidenceRepository;
import com.onboarding.account.repository.ConsentRecordRepository;
import com.onboarding.account.repository.ProductTermsDisclosureRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.service.ApplicationAccess;
import com.onboarding.account.service.AuditService;
import com.onboarding.account.service.ConsentService;
import com.onboarding.account.service.IdempotencyService;
import com.onboarding.account.service.TermsService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsentServiceTest {

  private static final Instant NOW = Instant.parse("2026-01-10T09:00:00Z");
  private final UUID applicantId = UUID.randomUUID();
  private final CurrentUser user = new CurrentUser(applicantId, UUID.randomUUID(), "a", "APPLICANT", applicantId,
      Set.of("APPLICANT"));
  private final UUID productId = UUID.randomUUID();
  private final UUID d1 = UUID.randomUUID();
  private final UUID d2 = UUID.randomUUID();
  private Application application;
  private ProductTermsVersion current;
  private ConsentRecordRepository consents;
  private ConsentDisclosureEvidenceRepository evidence;
  private ConsentService service;

  @BeforeEach
  void setUp() {
    application = Application.start(UUID.randomUUID(), "APP-1", applicantId, productId, NOW, "t");
    application.applyState(LifecycleState.DETAILS_CAPTURED, NOW, "t");
    application.applyState(LifecycleState.IDENTITY_PENDING, NOW, "t");
    application.applyState(LifecycleState.SCREENING, NOW, "t");
    application.applyState(LifecycleState.APPROVED, NOW, "t");
    current = new ProductTermsVersion(UUID.randomUUID(), productId, "v3.2", LocalDate.of(2025, 11, 1), "ref");
    ApplicationAccess access = mock(ApplicationAccess.class);
    when(access.owned(any(), any())).thenReturn(application);
    TermsService terms = mock(TermsService.class);
    when(terms.current(productId)).thenReturn(current);
    ProductTermsDisclosureRepository td = mock(ProductTermsDisclosureRepository.class);
    when(td.findByTermsVersionIdOrderByDisplayOrderAsc(current.getId())).thenReturn(List.of(
        new ProductTermsDisclosure(UUID.randomUUID(), current.getId(), d1, 1, true),
        new ProductTermsDisclosure(UUID.randomUUID(), current.getId(), d2, 2, true)));
    consents = mock(ConsentRecordRepository.class);
    when(consents.saveAndFlush(any(ConsentRecord.class))).thenAnswer(i -> i.getArgument(0));
    evidence = mock(ConsentDisclosureEvidenceRepository.class);
    IdempotencyService idempotency = mock(IdempotencyService.class);
    when(idempotency.begin(any(), any(), any(), any(), any())).thenReturn(IdempotencyOutcome.proceed());
    service = new ConsentService(access, terms, td, consents, evidence, idempotency, mock(AuditService.class),
        Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private AcceptTermsRequest request(UUID version, List<UUID> disclosures, boolean accepted, boolean marketing) {
    return new AcceptTermsRequest(version, accepted, disclosures, marketing, ConsentChannel.WEB);
  }

  @Test
  void aStaleTermsVersionIsRefusedWithTermsVersionNotCurrent() {
    assertThatThrownBy(() -> service.acceptTerms(application.getId(), user, "key-12345678",
        request(UUID.randomUUID(), List.of(d1, d2), true, false))).isInstanceOfSatisfying(ApiException.class,
            e -> assertThat(e.getCode()).isEqualTo("TERMS_VERSION_NOT_CURRENT"));
    verify(consents, never()).saveAndFlush(any());
  }

  @Test
  void anApplicationThatIsNotApprovedCannotAccept() {
    Application early = Application.start(UUID.randomUUID(), "APP-2", applicantId, productId, NOW, "t");
    ApplicationAccess access = mock(ApplicationAccess.class);
    when(access.owned(any(), any())).thenReturn(early);
    IdempotencyService idem = mock(IdempotencyService.class);
    when(idem.begin(any(), any(), any(), any(), any())).thenReturn(IdempotencyOutcome.proceed());
    ConsentService other = new ConsentService(access, mock(TermsService.class),
        mock(ProductTermsDisclosureRepository.class), consents, evidence, idem,
        mock(AuditService.class), Clock.fixed(NOW, ZoneOffset.UTC));
    assertThatThrownBy(() -> other.acceptTerms(early.getId(), user, "key-12345678",
        request(current.getId(), List.of(d1, d2), true, false))).isInstanceOf(ApiException.class);
  }

  @Test
  void everyRequiredDisclosureMustBeListed() {
    assertThatThrownBy(() -> service.acceptTerms(application.getId(), user, "key-12345678",
        request(current.getId(), List.of(d1), true, false))).isInstanceOf(ValidationException.class);
  }

  @Test
  void acceptingWritesOneEvidenceRowPerDisclosureWithServerTimeAndMarketingStaysSeparate() {
    var out = service.acceptTerms(application.getId(), user, "key-12345678",
        request(current.getId(), List.of(d1, d2), true, true));
    verify(evidence, times(2)).save(any(ConsentDisclosureEvidence.class));
    assertThat(out.body().consentedAt()).isEqualTo(NOW);
    assertThat(out.body().marketingOptIn()).isTrue();
    assertThat(out.body().termsAccepted()).isTrue();
  }

  @Test
  void declining_the_terms_is_a_validation_error() {
    assertThatThrownBy(() -> service.acceptTerms(application.getId(), user, "key-12345678",
        request(current.getId(), List.of(d1, d2), false, true))).isInstanceOf(ValidationException.class);
  }
}
