package com.onboarding.account.adapter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Sandbox gateway. Exact name is a MATCH, one differing name token a CLOSE_MATCH, anything else a NO_MATCH. An
 * account value ending {@code 0000} simulates a gateway that does not answer.
 */
@Component
@ConditionalOnProperty(name = "app.adapters.mode", havingValue = "sandbox", matchIfMissing = true)
public class SandboxCopAdapter implements CopPort {

  static final String UNAVAILABLE_SUFFIX = "0000";

  @Override
  public CopResult check(CopRequest request) {
    if (request.accountValue().endsWith(UNAVAILABLE_SUFFIX)) {
      throw new IllegalStateException("Sandbox gateway is not answering");
    }
    return new CopResult(classify(request.holderName(), request.payeeName()),
        "SBX-COP-" + Integer.toHexString(request.applicationId().hashCode()));
  }

  static Classification classify(String holder, String payee) {
    List<String> a = tokens(holder);
    List<String> b = tokens(payee);
    if (a.equals(b) && !a.isEmpty()) {
      return Classification.MATCH;
    }
    if (a.size() == b.size() && !a.isEmpty()) {
      long differing = 0;
      for (int i = 0; i < a.size(); i++) {
        if (!a.get(i).equals(b.get(i))) {
          differing++;
        }
      }
      if (differing == 1) {
        return Classification.CLOSE_MATCH;
      }
    }
    return Classification.NO_MATCH;
  }

  private static List<String> tokens(String name) {
    return name == null ? List.of() : Arrays.stream(name.trim().toLowerCase(Locale.ROOT).split("\\s+"))
        .filter(t -> !t.isEmpty()).toList();
  }
}
