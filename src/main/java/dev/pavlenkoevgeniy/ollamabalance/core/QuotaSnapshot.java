package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

public record QuotaSnapshot(Quota quota, RawResponse raw, Instant fetchedAt) {}
