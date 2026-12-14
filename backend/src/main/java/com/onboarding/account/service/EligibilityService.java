package com.onboarding.account.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onboarding.account.adapter.RulesEnginePort;
import com.onboarding.account.dto.application.AddressInput;
import com.onboarding.account.dto.application.ApplicationDetailsResponse;
import com.onboarding.account.dto.application.ApplicationResponse;
import com.onboarding.account.dto.application.DeclarationInput;
import com.onboarding.account.dto.application.DeclarationRequirement;
import com.onboarding.account.dto.application.EligibilityAnswerInput;
import com.onboarding.account.dto.application.EligibilityOutcome;
import com.onboarding.account.dto.application.EligibilityQuestion;
import com.onboarding.account.dto.application.EligibilityRequirementsResponse;
import com.onboarding.account.dto.application.SaveDetailsOutcome;
import com.onboarding.account.dto.application.SaveDetailsRequest;
import com.onboarding.account.dto.application.SaveDetailsResponse;
import com.onboarding.account.dto.common.FieldViolation;
import com.onboarding.account.dto.common.IdempotencyOutcome;
import com.onboarding.account.exception.ApiException;
import com.onboarding.account.exception.DependencyUnavailableException;
import com.onboarding.account.exception.ForbiddenException;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.exception.ValidationException;
import com.onboarding.account.mapper.ApplicationMapper;
import com.onboarding.account.mapper.ProductMapper;
import com.onboarding.account.model.AddressHistory;
import com.onboarding.account.model.Applicant;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.Declaration;
import com.onboarding.account.model.EligibilityAssessment;
import com.onboarding.account.model.IncomeSourceOfFunds;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.model.MeaningfulStage;
import com.onboarding.account.model.Product;
import com.onboarding.account.model.RuleDomain;
import com.onboarding.account.model.RulesetVersion;
import com.onboarding.account.model.SupportNeedCategory;
import com.onboarding.account.repository.AddressHistoryRepository;
import com.onboarding.account.repository.ApplicantRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.DeclarationRepository;
import com.onboarding.account.repository.EligibilityAssessmentRepository;
import com.onboarding.account.repository.IncomeSourceOfFundsRepository;
import com.onboarding.account.repository.ProductRepository;
import com.onboarding.account.repository.RulesetVersionRepository;
import com.onboarding.account.repository.VulnerabilityMarkerRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-002: eligibility requirements, validated details capture and the synchronous rules-engine assessment.
 * Only valid, complete details move STARTED to DETAILS_CAPTURED; a support need is never an input.
 */
@Service
@Transactional(readOnly = true)
public class EligibilityService {

  static final String OP_SAVE = "saveDetails";
  private static final Pattern UK_POSTCODE =
      Pattern.compile("^[A-Z]{1,2}[0-9][A-Z0-9]? ?[0-9][A-Z]{2}$");
  private static final Pattern COUNTRY = Pattern.compile("^[A-Z]{2}$");
  private static final Pattern CURRENCY = Pattern.compile("^[A-Z]{3}$");
  private static final int ADDRESS_COVERAGE_YEARS = 3;

  private final ApplicationRepository applications;
  private final ProductRepository products;
  private final ApplicantRepository applicants;
  private final AddressHistoryRepository addresses;
  private final EligibilityAssessmentRepository assessments;
  private final IncomeSourceOfFundsRepository incomes;
  private final DeclarationRepository declarations;
  private final VulnerabilityMarkerRepository markers;
  private final RulesetVersionRepository rulesets;
  private final RulesEnginePort engine;
  private final RulesEngineClient engineClient;
  private final LifecycleStateMachine stateMachine;
  private final IdempotencyService idempotency;
  private final ApplicationAccess access;
  private final ObjectMapper json;
  private final Clock clock;

  @SuppressWarnings("java:S107")
  public EligibilityService(ApplicationRepository applications, ProductRepository products,
      ApplicantRepository applicants, AddressHistoryRepository addresses,
      EligibilityAssessmentRepository assessments, IncomeSourceOfFundsRepository incomes,
      DeclarationRepository declarations, VulnerabilityMarkerRepository markers, RulesetVersionRepository rulesets,
      RulesEnginePort engine, RulesEngineClient engineClient, LifecycleStateMachine stateMachine,
      IdempotencyService idempotency, ApplicationAccess access, ObjectMapper json, Clock clock) {
    this.applications = applications;
    this.products = products;
    this.applicants = applicants;
    this.addresses = addresses;
    this.assessments = assessments;
    this.incomes = incomes;
    this.declarations = declarations;
    this.markers = markers;
    this.rulesets = rulesets;
    this.engine = engine;
    this.engineClient = engineClient;
    this.stateMachine = stateMachine;
    this.idempotency = idempotency;
    this.access = access;
    this.json = json;
    this.clock = clock;
  }

  // ---------------------------------------------------------------- requirements

  public EligibilityRequirementsResponse requirements(UUID productId, CurrentUser user) {
    if (!user.isApplicant()) {
      throw new ForbiddenException("Only an applicant can read the eligibility requirements");
    }
    Product product = products.findById(productId).filter(Product::isActive)
        .orElseThrow(() -> new NotFoundException("Product not found"));
    RulesetVersion ruleset = activeRuleset();
    RulesEnginePort.Requirements r = engineClient.requirements(engine, product.getProductType(),
        ruleset.getVersionLabel());
    return new EligibilityRequirementsResponse(productId, ruleset.getVersionLabel(),
        r.questions().stream().map(q -> new EligibilityQuestion(q.questionCode(), q.prompt(), q.answerType(),
            q.choices(), q.required())).toList(),
        r.declarations().stream().map(d -> new DeclarationRequirement(d.declarationType(), d.declarationVersion(),
            d.text())).toList(),
        r.sourceOfFundsCategories(), List.of(SupportNeedCategory.values()));
  }

  private RulesetVersion activeRuleset() {
    return rulesets.findByRuleDomainAndActiveTrueOrderByEffectiveFromDesc(RuleDomain.ELIGIBILITY).stream()
        .findFirst().orElseThrow(() -> new DependencyUnavailableException("No eligibility rule set is active"));
  }

  // ---------------------------------------------------------------- details read

  public ApplicationDetailsResponse details(UUID applicationId, CurrentUser user) {
    Application application = access.readable(applicationId, user);
    return buildDetails(application);
  }

  private ApplicationDetailsResponse buildDetails(Application application) {
    Applicant applicant = applicants.findById(application.getApplicantId())
        .orElseThrow(() -> new NotFoundException("Applicant not found"));
    EligibilityOutcome eligibility = assessments
        .findByApplicationIdAndCurrentMarker(application.getId(), EligibilityAssessment.CURRENT)
        .map(e -> ApplicationMapper.toOutcome(e, rulesets.findById(e.getRulesetVersionId())
            .map(RulesetVersion::getVersionLabel).orElse(null)))
        .orElse(null);
    return new ApplicationDetailsResponse(application.getId(), ApplicationMapper.toPersonal(applicant),
        addresses.findByApplicantIdOrderByResidentFromDesc(applicant.getId()).stream()
            .map(ApplicationMapper::toAddress).toList(),
        incomes.findByApplicationIdOrderByDeclaredAtDesc(application.getId()).stream().findFirst()
            .map(ApplicationMapper::toIncome).orElse(null),
        declarations.findByApplicationIdOrderByDeclarationTypeAsc(application.getId()).stream()
            .map(ApplicationMapper::toDeclaration).toList(),
        eligibility,
        markers.findByApplicationIdAndRevokedAtIsNullOrderBySupportNeedCategoryAsc(application.getId()).stream()
            .map(ApplicationMapper::toMarker).toList());
  }

  // ---------------------------------------------------------------- save

  @Transactional
  public SaveDetailsOutcome saveDetails(UUID applicationId, CurrentUser user, SaveDetailsRequest request,
      String idempotencyKey) {
    Application application = access.owned(applicationId, user);
    String principalRef = "user:" + user.userId();
    IdempotencyOutcome replay = idempotency.begin(OP_SAVE, principalRef, idempotencyKey, hash(request),
        applicationId);
    if (replay.replay()) {
      return new SaveDetailsOutcome(current(application), true);
    }
    if (application.getLifecycleState() != LifecycleState.STARTED
        && application.getLifecycleState() != LifecycleState.DETAILS_CAPTURED) {
      throw new ApiException(409, LifecycleStateMachine.INVALID_STATE_TRANSITION,
          "Details can no longer be changed in state " + application.getLifecycleState());
    }
    if (request.applicationVersion() != null && !request.applicationVersion().equals(application.getVersion())) {
      throw new ApiException(409, "OPTIMISTIC_LOCK_CONFLICT",
          "The application changed since you loaded it; reload and try again");
    }
    Product product = products.findById(application.getProductId())
        .orElseThrow(() -> new NotFoundException("Product not found"));
    RulesetVersion ruleset = activeRuleset();
    RulesEnginePort.Requirements requirements = engineClient.requirements(engine, product.getProductType(),
        ruleset.getVersionLabel());
    validate(request, requirements);

    Map<String, String> answers = new LinkedHashMap<>();
    for (EligibilityAnswerInput a : request.eligibilityAnswers()) {
      answers.put(a.questionCode(), a.answer().trim());
    }
    RulesEnginePort.AssessmentResult result = engineClient.assess(engine, new RulesEnginePort.AssessmentRequest(
        application.getId(), product.getProductType(), ruleset.getVersionLabel(), answers));

    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    String actor = user.principalId().toString();
    persistDetails(application, request, now);
    EligibilityAssessment assessment = persistAssessment(application, ruleset, result, now);
    if (application.getLifecycleState() == LifecycleState.STARTED) {
      stateMachine.transition(application, LifecycleState.DETAILS_CAPTURED, actor);
    }
    application.markStage(MeaningfulStage.ELIGIBILITY, actor);
    applications.saveAndFlush(application);
    idempotency.complete(OP_SAVE, principalRef, idempotencyKey, 200, applicationId.toString());
    return new SaveDetailsOutcome(new SaveDetailsResponse(ApplicationMapper.toResponse(application),
        ApplicationMapper.toOutcome(assessment, ruleset.getVersionLabel())), false);
  }

  private SaveDetailsResponse current(Application application) {
    EligibilityAssessment e = assessments
        .findByApplicationIdAndCurrentMarker(application.getId(), EligibilityAssessment.CURRENT)
        .orElseThrow(() -> new NotFoundException("Eligibility assessment not found"));
    String label = rulesets.findById(e.getRulesetVersionId()).map(RulesetVersion::getVersionLabel).orElse(null);
    return new SaveDetailsResponse(ApplicationMapper.toResponse(application), ApplicationMapper.toOutcome(e, label));
  }

  private String hash(SaveDetailsRequest request) {
    try {
      return TokenHasher.sha256Hex(json.writeValueAsString(request));
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("The request cannot be hashed", e);
    }
  }

  private void persistDetails(Application application, SaveDetailsRequest r, Instant now) {
    Applicant applicant = applicants.findById(application.getApplicantId())
        .orElseThrow(() -> new NotFoundException("Applicant not found"));
    var p = r.personalDetails();
    applicant.updateDetails(p.givenName().trim(), p.familyName().trim(),
        p.preferredName() == null || p.preferredName().isBlank() ? null : p.preferredName().trim(),
        p.dateOfBirth(), p.phone().trim(), application.getApplicantId().toString());

    addresses.deleteByApplicantId(applicant.getId());
    incomes.deleteByApplicationId(application.getId());
    declarations.deleteByApplicationId(application.getId());
    addresses.flush();
    for (AddressInput a : r.addresses()) {
      addresses.save(new AddressHistory(UUID.randomUUID(), applicant.getId(), a.addressLine1().trim(),
          blankToNull(a.addressLine2()), a.townCity().trim(), blankToNull(a.region()), normalisePostcode(a),
          a.countryCode(), a.residentFrom(), a.isCurrent() ? null : a.residentTo(), a.isCurrent(), true));
    }
    var i = r.income();
    incomes.save(new IncomeSourceOfFunds(UUID.randomUUID(), application.getId(), i.annualIncomeMinor(),
        i.currencyCode(), i.sourceOfFundsCategory(), blankToNull(i.sourceOfFundsText()),
        blankToNull(i.openBankingConsentReference()), now));
    for (DeclarationInput d : r.declarations()) {
      declarations.save(new Declaration(UUID.randomUUID(), application.getId(), d.declarationType(),
          d.declarationVersion(), d.isAffirmed(), now));
    }
  }

  private EligibilityAssessment persistAssessment(Application application, RulesetVersion ruleset,
      RulesEnginePort.AssessmentResult result, Instant now) {
    assessments.findByApplicationIdAndCurrentMarker(application.getId(), EligibilityAssessment.CURRENT)
        .ifPresent(previous -> {
          previous.retire();
          assessments.saveAndFlush(previous);
        });
    String snapshot;
    try {
      snapshot = json.writeValueAsString(result);
    } catch (JsonProcessingException e) {
      snapshot = null;
    }
    return assessments.saveAndFlush(new EligibilityAssessment(UUID.randomUUID(), application.getId(),
        ruleset.getId(), result.eligible(), result.basicAccountEligible(), now, result.outcomeReasonCode(),
        snapshot, result.evidenceReference()));
  }

  // ---------------------------------------------------------------- validation (LLD 7.2)

  private void validate(SaveDetailsRequest r, RulesEnginePort.Requirements requirements) {
    List<FieldViolation> errors = new ArrayList<>();
    LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));

    Map<String, String> answered = new LinkedHashMap<>();
    for (EligibilityAnswerInput a : r.eligibilityAnswers()) {
      answered.put(a.questionCode(), a.answer().trim());
    }
    for (RulesEnginePort.Question q : requirements.questions()) {
      String answer = answered.get(q.questionCode());
      String field = "eligibilityAnswers." + q.questionCode();
      if (answer == null || answer.isEmpty()) {
        if (q.required()) {
          errors.add(violation(field, "REQUIRED", "Answer this question"));
        }
      } else if (!q.choices().isEmpty() && !q.choices().contains(answer.toLowerCase(Locale.ROOT))
          && !q.choices().contains(answer)) {
        errors.add(violation(field, "INVALID", "Choose one of the offered answers"));
      }
    }

    if (!r.personalDetails().dateOfBirth().isBefore(today)) {
      errors.add(violation("personalDetails.dateOfBirth", "INVALID", "Enter a date of birth in the past"));
    }
    validateAddresses(r.addresses(), today, errors);

    var income = r.income();
    if (!CURRENCY.matcher(income.currencyCode()).matches()) {
      errors.add(violation("income.currencyCode", "INVALID", "Use a three-letter currency code, for example GBP"));
    }
    if (!requirements.sourceOfFundsCategories().contains(income.sourceOfFundsCategory())) {
      errors.add(violation("income.sourceOfFundsCategory", "INVALID", "Choose where your money comes from"));
    }

    Set<String> seen = new HashSet<>();
    for (DeclarationInput d : r.declarations()) {
      if (!seen.add(d.declarationType() + "|" + d.declarationVersion())) {
        errors.add(violation("declarations", "DUPLICATE", "Each declaration may be given once"));
      }
    }
    for (RulesEnginePort.DeclarationText required : requirements.declarations()) {
      boolean affirmed = r.declarations().stream().anyMatch(d -> d.declarationType().equals(required.declarationType())
          && d.declarationVersion().equals(required.declarationVersion()) && Boolean.TRUE.equals(d.isAffirmed()));
      if (!affirmed) {
        errors.add(violation("declarations." + required.declarationType(), "REQUIRED",
            "Confirm this statement: " + required.text()));
      }
    }
    if (!errors.isEmpty()) {
      throw new ValidationException("The details are not valid", errors);
    }
  }

  private void validateAddresses(List<AddressInput> list, LocalDate today, List<FieldViolation> errors) {
    long current = list.stream().filter(a -> Boolean.TRUE.equals(a.isCurrent())).count();
    if (current != 1) {
      errors.add(violation("addresses", "INVALID", "Exactly one address must be your current address"));
    }
    for (int i = 0; i < list.size(); i++) {
      AddressInput a = list.get(i);
      String f = "addresses[" + i + "].";
      if (!COUNTRY.matcher(a.countryCode()).matches()) {
        errors.add(violation(f + "countryCode", "INVALID", "Use a two-letter country code, for example GB"));
      } else if ("GB".equals(a.countryCode()) && !UK_POSTCODE.matcher(normalisePostcode(a)).matches()) {
        errors.add(violation(f + "postcode", "INVALID", "Enter a full UK postcode, for example LS1 4AP"));
      }
      if (a.residentFrom().isAfter(today)) {
        errors.add(violation(f + "residentFrom", "INVALID", "The date you moved in cannot be in the future"));
      }
      if (!Boolean.TRUE.equals(a.isCurrent())) {
        if (a.residentTo() == null) {
          errors.add(violation(f + "residentTo", "REQUIRED", "Say when you left a previous address"));
        } else if (a.residentTo().isBefore(a.residentFrom())) {
          errors.add(violation(f + "residentTo", "INVALID", "You cannot leave before you moved in"));
        }
      }
    }
    if (current == 1) {
      checkCoverageAndOverlap(list, today, errors);
    }
  }

  private void checkCoverageAndOverlap(List<AddressInput> list, LocalDate today, List<FieldViolation> errors) {
    List<AddressInput> sorted = list.stream().filter(a -> Boolean.TRUE.equals(a.isCurrent())
        || a.residentTo() != null).sorted(Comparator.comparing(AddressInput::residentFrom)).toList();
    for (int i = 1; i < sorted.size(); i++) {
      LocalDate previousEnd = end(sorted.get(i - 1), today);
      if (sorted.get(i).residentFrom().isBefore(previousEnd)) {
        errors.add(violation("addresses", "OVERLAP", "Your address dates overlap"));
        break;
      }
    }
    AddressInput currentAddress = list.stream().filter(a -> Boolean.TRUE.equals(a.isCurrent())).findFirst()
        .orElseThrow();
    if (currentAddress.residentFrom().isAfter(today.minusYears(ADDRESS_COVERAGE_YEARS)) && list.size() < 2) {
      errors.add(violation("addresses", "REQUIRED",
          "Add your previous address: you moved in within the last " + ADDRESS_COVERAGE_YEARS + " years"));
    }
  }

  private static LocalDate end(AddressInput a, LocalDate today) {
    return Boolean.TRUE.equals(a.isCurrent()) || a.residentTo() == null ? today : a.residentTo();
  }

  private static String normalisePostcode(AddressInput a) {
    return a.postcode().trim().toUpperCase(Locale.ROOT);
  }

  private static String blankToNull(String s) {
    return s == null || s.isBlank() ? null : s.trim();
  }

  private static FieldViolation violation(String field, String code, String message) {
    return new FieldViolation(field, code, message);
  }
}
