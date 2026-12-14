package com.onboarding.account.service;

import com.onboarding.account.dto.account.AccountIdentifierResponse;
import com.onboarding.account.dto.account.AccountResponse;
import com.onboarding.account.dto.event.RecordEventCommand;
import com.onboarding.account.exception.NotFoundException;
import com.onboarding.account.model.Account;
import com.onboarding.account.model.AccountIdentifier;
import com.onboarding.account.model.ActorType;
import com.onboarding.account.model.Application;
import com.onboarding.account.model.CustomerNotification;
import com.onboarding.account.model.EventName;
import com.onboarding.account.model.IdentifierType;
import com.onboarding.account.model.LifecycleState;
import com.onboarding.account.repository.AccountIdentifierRepository;
import com.onboarding.account.repository.AccountRepository;
import com.onboarding.account.repository.ApplicationRepository;
import com.onboarding.account.repository.CustomerNotificationRepository;
import com.onboarding.account.security.CurrentUser;
import com.onboarding.account.util.CorrelationContext;
import com.onboarding.account.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Writes the opened account (only after authoritative core-banking success) and reads it back masked. */
@Service
public class AccountService {

  private final ApplicationAccess access;
  private final ApplicationRepository applications;
  private final AccountRepository accounts;
  private final AccountIdentifierRepository identifiers;
  private final CustomerNotificationRepository notifications;
  private final LifecycleStateMachine stateMachine;
  private final ApplicationEventService events;
  private final Clock clock;

  public AccountService(ApplicationAccess access, ApplicationRepository applications, AccountRepository accounts,
      AccountIdentifierRepository identifiers, CustomerNotificationRepository notifications,
      LifecycleStateMachine stateMachine, ApplicationEventService events, Clock clock) {
    this.access = access;
    this.applications = applications;
    this.accounts = accounts;
    this.identifiers = identifiers;
    this.notifications = notifications;
    this.stateMachine = stateMachine;
    this.events = events;
    this.clock = clock;
  }

  /** True when an account was written; false when the application is no longer APPROVED or already has one. */
  @Transactional
  public boolean recordOpened(UUID applicationId, String idempotencyKey, String coreReference, String sortCode,
      String accountNumber) {
    Application application = applications.findById(applicationId).orElseThrow();
    if (application.getLifecycleState() != LifecycleState.APPROVED || accounts.findByApplicationId(applicationId).isPresent()) {
      return false;
    }
    Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
    Account account = accounts.saveAndFlush(new Account(UUID.randomUUID(), applicationId, application.getProductId(),
        coreReference, now, idempotencyKey, CorrelationContext.current(), ReferralService.SYSTEM_ACTOR));
    identifiers.save(new AccountIdentifier(UUID.randomUUID(), account.getId(), IdentifierType.SORT_CODE,
        TokenHasher.sha256Hex(sortCode), maskSortCode(sortCode), now));
    identifiers.save(new AccountIdentifier(UUID.randomUUID(), account.getId(), IdentifierType.ACCOUNT_NUMBER,
        TokenHasher.sha256Hex(accountNumber), maskAccountNumber(accountNumber), now));
    stateMachine.transition(application, LifecycleState.ACCOUNT_OPENED, ReferralService.SYSTEM_ACTOR);
    applications.saveAndFlush(application);
    events.record(RecordEventCommand.of(applicationId, EventName.ACCOUNT_OPENED, ActorType.SYSTEM, null));
    notifications.save(new CustomerNotification(applicationId, "ACCOUNT_OPENED", account.getId().toString(), now,
        CorrelationContext.current()));
    return true;
  }

  @Transactional(readOnly = true)
  public AccountResponse getForApplication(UUID applicationId, CurrentUser user) {
    access.readable(applicationId, user);
    return accounts.findByApplicationId(applicationId).map(a -> view(a, user))
        .orElseThrow(() -> new NotFoundException("The account has not been opened yet"));
  }

  @Transactional(readOnly = true)
  public AccountResponse get(UUID accountId, CurrentUser user) {
    Optional<Account> account = accounts.findById(accountId);
    Account found = account.orElseThrow(() -> new NotFoundException("Account not found"));
    access.readable(found.getApplicationId(), user);
    return view(found, user);
  }

  private AccountResponse view(Account a, CurrentUser user) {
    List<AccountIdentifierResponse> ids = identifiers.findByAccountId(a.getId()).stream()
        .sorted(Comparator.comparing(AccountIdentifier::getIdentifierType))
        .map(i -> new AccountIdentifierResponse(i.getId(), i.getIdentifierType(), i.getMaskedValue(),
            i.getIdentifierStatus(), i.getIssuedAt())).toList();
    return new AccountResponse(a.getId(), a.getApplicationId(), a.getProductId(),
        user.isAnalyst() ? a.getCoreBankingReference() : null, a.getAccountStatus(), a.getOpenedAt(), ids);
  }

  static String maskSortCode(String sortCode) {
    return "**-**-" + sortCode.substring(Math.max(0, sortCode.length() - 2));
  }

  static String maskAccountNumber(String number) {
    return "****" + number.substring(Math.max(0, number.length() - 4));
  }
}
