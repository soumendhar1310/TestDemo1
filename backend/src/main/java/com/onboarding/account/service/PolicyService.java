package com.onboarding.account.service;

import com.onboarding.account.exception.PolicyNotConfiguredException;
import com.onboarding.account.model.ApprovalStatus;
import com.onboarding.account.model.PolicySetting;
import com.onboarding.account.repository.PolicySettingRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Typed access to {@code policy_setting}. A PENDING_APPROVAL or null value is never guessed. */
@Service
@Transactional(readOnly = true)
public class PolicyService {

  public static final String LOGIN_MAX_ATTEMPTS = "auth.login.rate_limit.max_attempts";
  public static final String LOGIN_WINDOW_SECONDS = "auth.login.rate_limit.window.seconds";
  public static final String SESSION_INACTIVITY_MINUTES = "auth.session.inactivity_timeout.minutes";
  public static final String SESSION_ACTIVITY_THROTTLE_SECONDS = "auth.session.activity_throttle.seconds";
  public static final String WORK_ITEM_MAX_ATTEMPTS = "work_item.max_attempts";
  public static final String WORK_ITEM_BACKOFF_SECONDS = "work_item.retry_backoff.seconds";
  public static final String IDEMPOTENCY_RETENTION_HOURS = "idempotency.retention.hours";
  public static final String API_PAGE_MAX_SIZE = "api.page.max_size";
  public static final String API_BATCH_IDS_MAX = "api.batch_ids.max";
  public static final String RESUMPTION_TOKEN_TTL_HOURS = "application.resumption.token_ttl.hours";
  public static final String RULES_ENGINE_TIMEOUT_MS = "adapter.timeout.rules_engine.ms";
  public static final String REFERRAL_DECISION_TARGET_HOURS = "referral.decision_target.hours";
  public static final String IDENTITY_FALLBACK_DOCUMENT_TYPES = "identity.fallback.document_types";
  public static final String RISK_RATING_THRESHOLDS = "risk.rating.thresholds";
  public static final String OPENING_REQUIRED_GATES = "opening.required_gates";
  public static final String COP_TIMEOUT_MS = "adapter.timeout.cop.ms";
  public static final String BASIC_ACCOUNT_OFFER = "decision.basic_account.offer_on_eligible_decline";

  private final PolicySettingRepository repository;

  public PolicyService(PolicySettingRepository repository) {
    this.repository = repository;
  }

  /** Throws {@link PolicyNotConfiguredException} when pending approval, null or unparseable. */
  public String getText(String key) {
    return find(key).orElseThrow(() -> new PolicyNotConfiguredException(key));
  }

  public int getInt(String key) {
    try {
      return Integer.parseInt(getText(key).trim());
    } catch (NumberFormatException e) {
      throw new PolicyNotConfiguredException(key);
    }
  }

  public boolean getBoolean(String key) {
    String value = getText(key).trim();
    if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
      throw new PolicyNotConfiguredException(key);
    }
    return Boolean.parseBoolean(value);
  }

  /** Empty when the value is not configured; for optional behaviour only (never for a gate). */
  public Optional<Integer> findInt(String key) {
    try {
      return find(key).map(v -> Integer.parseInt(v.trim()));
    } catch (NumberFormatException e) {
      return Optional.empty();
    }
  }

  private Optional<String> find(String key) {
    return repository.findById(key)
        .filter(p -> p.getApprovalStatus() != ApprovalStatus.PENDING_APPROVAL)
        .map(PolicySetting::getValueText)
        .filter(v -> !v.isBlank());
  }
}
