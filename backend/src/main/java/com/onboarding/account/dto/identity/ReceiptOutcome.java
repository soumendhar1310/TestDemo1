package com.onboarding.account.dto.identity;

/** A receipt plus whether it was replayed from an earlier request with the same idempotency key. */
public record ReceiptOutcome(WorkItemReceipt receipt, boolean replayed) {}
