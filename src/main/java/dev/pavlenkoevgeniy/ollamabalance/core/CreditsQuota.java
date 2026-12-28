package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

/** Money branch: what the account can still spend, against the plan's allowance. */
public record CreditsQuota(
    double includedUsd,
    double purchasedUsd,
    Double allowanceUsd,
    Instant periodEnd) implements Quota {}
