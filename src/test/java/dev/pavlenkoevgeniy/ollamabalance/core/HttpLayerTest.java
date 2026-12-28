package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.time.Instant;
import java.util.Map;
import org.junit.Test;

public class HttpLayerTest {
  private static final String URL = "https://ollama.com/api/balance";
  private static final String SECRET = "super-secret-key";

  private static RequestError failure(HttpTransport transport) {
    try {
      HttpLayer.getJson(URL, SECRET, transport);
      fail("Expected RequestError");
      return null;
    } catch (RequestError error) {
      return error;
    }
  }

  @Test
  public void successfulResponseReturnsParsedBodyAndRawResponse() throws Exception {
    HttpTransport transport = (url, key) -> {
      assertEquals(URL, url);
      assertEquals(SECRET, key);
      return new HttpTransport.TransportResponse(200, "{\"included\":{\"balance_usd\":1}}", null);
    };
    HttpLayer.Fetched fetched = HttpLayer.getJson(URL, SECRET, transport);
    assertTrue(Json.isObject(fetched.body()));
    assertEquals(200, fetched.raw().status());
    assertEquals(URL, fetched.raw().url());
    assertNotNull(fetched.raw().receivedAt());
  }

  @Test
  public void parseRetryAfterReadsSeconds() {
    assertEquals(Long.valueOf(30L), HttpLayer.parseRetryAfter("30", Instant.now()));
    assertEquals(Long.valueOf(0L), HttpLayer.parseRetryAfter("0", Instant.now()));
    assertEquals(Long.valueOf(2L), HttpLayer.parseRetryAfter("1.2", Instant.now()));
  }

  @Test
  public void parseRetryAfterReadsHttpDate() {
    Instant now = Instant.parse("2026-10-07T20:00:00Z");
    assertEquals(
        Long.valueOf(45L),
        HttpLayer.parseRetryAfter("Wed, 07 Oct 2026 20:00:45 GMT", now));
  }

  @Test
  public void parseRetryAfterIgnoresUnparseableAndAbsentValues() {
    assertNull(HttpLayer.parseRetryAfter(null, Instant.now()));
    assertNull(HttpLayer.parseRetryAfter("", Instant.now()));
    assertNull(HttpLayer.parseRetryAfter("soon", Instant.now()));
    assertNull(HttpLayer.parseRetryAfter("-5", Instant.now()));
  }

  @Test
  public void rateLimitKeepsWaitAndRawBody() {
    RequestError error = failure((url, key) ->
        new HttpTransport.TransportResponse(429, "{\"error\":\"slow down\"}", "30"));
    assertEquals(RequestError.Kind.RATE_LIMIT, error.kind);
    assertEquals(Integer.valueOf(429), error.status);
    assertEquals(Long.valueOf(30L), error.retryAfterSeconds);
    assertNotNull(error.raw);
    assertEquals(429, error.raw.status());
    assertTrue(error.raw.body().contains("slow down"));
    assertTrue(error.getMessage().contains("Retry after 30s"));
  }

  @Test
  public void rejectedKeyIsAuthAndNeverCarriesTheKey() {
    RequestError error = failure((url, key) ->
        new HttpTransport.TransportResponse(401, "{\"error\":\"invalid credentials\"}", null));
    assertEquals(RequestError.Kind.AUTH, error.kind);
    assertEquals(Integer.valueOf(401), error.status);
    String carried = error.getMessage() + " " + error.raw.body();
    assertFalse(carried.contains(SECRET));
  }

  @Test
  public void nonOkStatusIsHttpError() {
    RequestError error = failure((url, key) ->
        new HttpTransport.TransportResponse(500, "oops", null));
    assertEquals(RequestError.Kind.HTTP, error.kind);
    assertEquals(Integer.valueOf(500), error.status);
    assertEquals("ollama.com answered HTTP 500.", error.getMessage());
  }

  @Test
  public void invalidJsonIsParseErrorWithRawBody() {
    RequestError error = failure((url, key) ->
        new HttpTransport.TransportResponse(200, "<html>nope</html>", null));
    assertEquals(RequestError.Kind.PARSE, error.kind);
    assertTrue(error.raw.body().contains("nope"));
  }

  @Test
  public void networkExceptionIsSanitized() {
    RequestError error = failure((url, key) -> {
      throw new RuntimeException("connection failed for " + key);
    });
    assertEquals(RequestError.Kind.NETWORK, error.kind);
    assertNull(error.raw);
    assertFalse(error.getMessage().contains(SECRET));
    assertTrue(error.getMessage().contains("***"));
  }

  @Test
  public void rawBodyIsBounded() throws Exception {
    String longBody = "{\"x\":\"" + "a".repeat(9000) + "\"}";
    HttpTransport transport = (url, key) -> new HttpTransport.TransportResponse(200, longBody, null);
    HttpLayer.Fetched fetched = HttpLayer.getJson(URL, SECRET, transport);
    assertNotNull(fetched.raw().body());
    assertTrue(fetched.raw().body().length() <= HttpLayer.MAX_RAW_CHARS + "… (truncated)".length());
    assertTrue(fetched.raw().body().endsWith("… (truncated)"));
    assertTrue(Json.isObject(fetched.body()));
    assertTrue(((Map<?, ?>) fetched.body()).containsKey("x"));
  }
}
