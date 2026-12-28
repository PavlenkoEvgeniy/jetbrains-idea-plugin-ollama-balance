package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

public record Spend(double usd, String range, Instant from, Instant until) {}
