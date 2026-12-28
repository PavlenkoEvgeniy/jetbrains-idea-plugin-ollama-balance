package dev.pavlenkoevgeniy.ollamabalance.core;

/**
 * A classified failure of an ollama.com request. The API key is never part of
 * the message or of {@link #raw}.
 */
public final class RequestError extends Exception {
  public enum Kind {
    AUTH,
    HTTP,
    RATE_LIMIT,
    NETWORK,
    PARSE
  }

  public final Kind kind;
  public final Integer status;
  /** From the {@code Retry-After} header of a 429, in seconds. */
  public final Long retryAfterSeconds;
  public final RawResponse raw;

  public RequestError(Kind kind, String detail) {
    this(kind, detail, null, null, null);
  }

  public RequestError(Kind kind, String detail, Integer status, Long retryAfterSeconds, RawResponse raw) {
    super(detail);
    this.kind = kind;
    this.status = status;
    this.retryAfterSeconds = retryAfterSeconds;
    this.raw = raw;
  }
}
