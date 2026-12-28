package dev.pavlenkoevgeniy.ollamabalance.core;

/** Pure scheduling policy: interval clamping, backoff and Retry-After ceilings. */
public final class PollingPolicy {
  public static final int DEFAULT_INTERVAL_SECONDS = 120;
  public static final int MIN_INTERVAL_SECONDS = 30;
  public static final int MAX_INTERVAL_SECONDS = 1800;
  public static final int MAX_BACKOFF_MULTIPLIER = 8;
  /** Ceiling on a `Retry-After` the server may ask us to wait out. */
  public static final long MAX_WAIT_SECONDS = 4L * 60 * 60;

  private PollingPolicy() {}

  public static int clampInterval(int seconds) {
    return Math.min(MAX_INTERVAL_SECONDS, Math.max(MIN_INTERVAL_SECONDS, seconds));
  }

  /** The next multiplier after a failure: doubles until the ceiling. */
  public static int nextBackoffMultiplier(int current) {
    if (current >= MAX_BACKOFF_MULTIPLIER) return MAX_BACKOFF_MULTIPLIER;
    return Math.min(MAX_BACKOFF_MULTIPLIER, Math.max(1, current) * 2);
  }

  public static long nextDelaySeconds(int baseIntervalSeconds, int backoffMultiplier, Long retryAfterSeconds) {
    long base = (long) clampInterval(baseIntervalSeconds) * Math.max(1, Math.min(MAX_BACKOFF_MULTIPLIER, backoffMultiplier));
    long retryAfter = retryAfterSeconds == null ? 0L : Math.max(0L, retryAfterSeconds);
    return Math.min(MAX_WAIT_SECONDS, Math.max(base, retryAfter));
  }
}
