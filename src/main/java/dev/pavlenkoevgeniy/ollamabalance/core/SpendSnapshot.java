package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

public record SpendSnapshot(Spend spend, RawResponse raw, Instant fetchedAt) {}
