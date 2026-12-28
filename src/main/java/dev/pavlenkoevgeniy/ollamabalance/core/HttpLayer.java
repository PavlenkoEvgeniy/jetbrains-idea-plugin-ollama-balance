package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Shared HTTP layer for the ollama.com endpoints.
 *
 * <p>The API key travels in the Authorization header and is never echoed into
 * an error message, the diagnostics view, or the clipboard — the raw response
 * captured here is the response body, which does not contain it.</p>
 */
public final class HttpLayer {
  /** Keeps a copy of the body bounded, so a hostile response cannot balloon memory. */
  public static final int MAX_RAW_CHARS = 8192;

  private HttpLayer() {}

  public record Fetched(Object body, RawResponse raw) {}

  public static Fetched getJson(String url, String apiKey, HttpTransport transport) throws RequestError {
    HttpTransport.TransportResponse response;
    try {
      response = transport.get(url, apiKey);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new RequestError(RequestError.Kind.NETWORK, "Network request interrupted.");
    } catch (Exception e) {
      throw new RequestError(
          RequestError.Kind.NETWORK,
          "Network request failed: " + safeExceptionText(e, apiKey));
    }

    String text = response.body() == null ? "" : response.body();
    String bodyForRaw = text.length() > MAX_RAW_CHARS
        ? text.substring(0, MAX_RAW_CHARS) + "… (truncated)"
        : text;
    RawResponse raw = new RawResponse(url, response.status(), bodyForRaw, Instant.now());

    int status = response.status();
    if (status == 401 || status == 403) {
      throw new RequestError(
          RequestError.Kind.AUTH,
          "ollama.com rejected the API key (HTTP 401/403).",
          status,
          null,
          raw);
    }
    if (status == 429) {
      Long retryAfterSeconds = parseRetryAfter(response.retryAfterHeader(), Instant.now());
      String wait = retryAfterSeconds == null ? "" : " Retry after " + retryAfterSeconds + "s.";
      throw new RequestError(
          RequestError.Kind.RATE_LIMIT,
          "ollama.com rate-limited the request (HTTP 429)." + wait,
          429,
          retryAfterSeconds,
          raw);
    }
    if (status < 200 || status >= 300) {
      throw new RequestError(
          RequestError.Kind.HTTP,
          "ollama.com answered HTTP " + status + ".",
          status,
          null,
          raw);
    }

    Object body;
    try {
      body = Json.parse(text);
    } catch (Json.JsonParseException e) {
      throw new RequestError(RequestError.Kind.PARSE, "Response is not valid JSON.", status, null, raw);
    }
    return new Fetched(body, raw);
  }

  /**
   * {@code Retry-After} is either a number of seconds or an HTTP date. Returns
   * whole seconds, or null when the header is absent or unparseable.
   */
  public static Long parseRetryAfter(String value, Instant now) {
    if (value == null) return null;
    String trimmed = value.trim();
    if (trimmed.isEmpty()) return null;

    try {
      double seconds = Double.parseDouble(trimmed);
      if (!Double.isFinite(seconds) || seconds < 0) return null;
      return (long) Math.ceil(seconds);
    } catch (NumberFormatException ignored) {
      // not a number — try an HTTP date below
    }

    try {
      ZonedDateTime at = ZonedDateTime.parse(trimmed, DateTimeFormatter.RFC_1123_DATE_TIME);
      long millis = Duration.between(now, at.toInstant()).toMillis();
      if (millis <= 0) return 0L;
      return (millis + 999) / 1000;
    } catch (DateTimeParseException e) {
      return null;
    }
  }

  private static String safeExceptionText(Exception error, String apiKey) {
    String text = String.valueOf(error);
    if (apiKey != null && !apiKey.isEmpty()) {
      text = text.replace(apiKey, "***");
    }
    return text;
  }
}
