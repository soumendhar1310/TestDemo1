package com.onboarding.account.adapter;

import com.onboarding.account.util.TokenHasher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Deterministic sandbox: sort code 00-00-00 and an 8-digit number derived from the idempotency key. */
@Component
@ConditionalOnProperty(name = "app.adapters.mode", havingValue = "sandbox", matchIfMissing = true)
public class SandboxCoreBankingAdapter implements CoreBankingPort {

  @Override
  public OpenResult openAccount(OpenRequest request) {
    String digest = TokenHasher.sha256Hex(request.idempotencyKey());
    long n = Long.parseLong(digest.substring(0, 12), 16) % 90_000_000L + 10_000_000L;
    String number = Long.toString(n);
    return new OpenResult(true, "SBX-ACC-" + number, "00-00-00", number);
  }
}
