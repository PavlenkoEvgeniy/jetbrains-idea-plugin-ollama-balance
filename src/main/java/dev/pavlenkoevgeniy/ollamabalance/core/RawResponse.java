package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

/** The response as it arrived, kept so the user can paste it into a bug report. */
public record RawResponse(String url, int status, String body, Instant receivedAt) {}
