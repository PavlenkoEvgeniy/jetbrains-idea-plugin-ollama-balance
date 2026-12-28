package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

/** A legacy usage window; {@code used} is the domain fraction 0..1 already used. */
public record QuotaWindow(WindowName name, double used, Instant resetsAt) {}
