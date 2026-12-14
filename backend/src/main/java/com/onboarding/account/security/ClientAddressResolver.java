package com.onboarding.account.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.regex.Pattern;

/** Client address from the first {@code X-Forwarded-For} entry (set by the BFF/gateway), else the socket peer. */
public final class ClientAddressResolver {

  private static final Pattern SAFE = Pattern.compile("^[0-9A-Fa-f:.]{3,45}$");

  private ClientAddressResolver() {}

  public static String resolve(HttpServletRequest request) {
    String forwarded = request.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) {
      String first = forwarded.split(",")[0].trim();
      if (SAFE.matcher(first).matches()) {
        return first;
      }
    }
    String remote = request.getRemoteAddr();
    return remote == null || remote.isBlank() ? "unknown" : remote;
  }
}
