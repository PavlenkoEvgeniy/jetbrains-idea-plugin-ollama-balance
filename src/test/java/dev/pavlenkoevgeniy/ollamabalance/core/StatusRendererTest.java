package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.Instant;
import java.util.List;
import org.junit.Test;

public class StatusRendererTest {
  private static final Instant FETCHED = Instant.parse("2026-10-22T13:54:37Z");

  private static Snapshot credits(double included, double purchased, Double allowance, Spend spend) {
    CreditsQuota quota = new CreditsQuota(
        included,
        purchased,
        allowance,
        Instant.parse("2026-10-15T09:30:00Z"));
    return new Snapshot(new QuotaSnapshot(quota, null, FETCHED), spend);
  }

  private static Snapshot percent(Spend spend) {
    List<QuotaWindow> windows = List.of(
        new QuotaWindow(WindowName.SESSION, 0.25, Instant.parse("2026-10-01T07:00:00Z")),
        new QuotaWindow(WindowName.WEEKLY, 0.60, Instant.parse("2026-10-05T00:00:00Z")),
        new QuotaWindow(WindowName.MONTHLY, 0.20, Instant.parse("2026-10-31T00:00:00Z")));
    return new Snapshot(new QuotaSnapshot(new PercentQuota(windows), null, FETCHED), spend);
  }

  @Test
  public void creditsBranchShowsRemainingAmount() {
    StatusRenderer.ShortText text = StatusRenderer.shortText(new View.Ok(credits(72.5, 25, 100.0, null)));
    assertEquals("☁ Ollama $97.50", text.text());
    assertEquals(0.275, text.used(), 1e-9);
    assertEquals(StatusRenderer.Tone.NORMAL, StatusRenderer.tone(text.used()));
  }

  @Test
  public void colourThresholdsAreOrangeAtHalfAndRedAtNinetyPercent() {
    assertEquals(StatusRenderer.Tone.WARNING,
        StatusRenderer.tone(StatusRenderer.shortText(new View.Ok(credits(50, 0, 100.0, null))).used()));
    assertEquals(StatusRenderer.Tone.DANGER,
        StatusRenderer.tone(StatusRenderer.shortText(new View.Ok(credits(10, 0, 100.0, null))).used()));
  }

  @Test
  public void purchasedCreditsDoNotHidePlanExhaustion() {
    StatusRenderer.ShortText text = StatusRenderer.shortText(new View.Ok(credits(10, 500, 100.0, null)));
    assertEquals("☁ Ollama $510.00", text.text());
    assertEquals(StatusRenderer.Tone.DANGER, StatusRenderer.tone(text.used()));
  }

  @Test
  public void noAllowanceMeansNoColour() {
    StatusRenderer.ShortText text = StatusRenderer.shortText(new View.Ok(credits(0, 0, 0.0, null)));
    assertNull(text.used());
    assertEquals(StatusRenderer.Tone.NORMAL, StatusRenderer.tone(text.used()));
  }

  @Test
  public void legacyBranchShowsPrimaryWindowPercentage() {
    StatusRenderer.ShortText text = StatusRenderer.shortText(new View.Ok(percent(null)));
    assertEquals("☁ Ollama 80%", text.text());
    assertEquals(0.20, text.used(), 1e-9);
  }

  @Test
  public void noKeyStateExplainsWhereToCreateAndHowToSetKey() {
    View view = new View.NoKey(null);
    assertEquals("🔑 Ollama: no key", StatusRenderer.shortText(view).text());
    String tooltip = StatusRenderer.tooltipHtml(view);
    assertTrue(tooltip.contains("No API key set"));
    assertTrue(tooltip.contains("https://ollama.com/settings/keys"));
    assertTrue(tooltip.contains("Set API Key"));
    assertTrue(StatusRenderer.detailsText(view).contains("ollama.com/settings/keys"));
  }

  @Test
  public void networkErrorKeepsStaleValueWithMark() {
    Snapshot snapshot = credits(72.5, 25, 100.0, null);
    RequestError error = new RequestError(RequestError.Kind.NETWORK, "Network request failed: offline");
    View view = new View.Failed(error, snapshot, FETCHED);
    StatusRenderer.ShortText text = StatusRenderer.shortText(view);
    assertEquals("☁ Ollama $97.50 ⚠", text.text());
    assertNotNullUsed(text);
    String tooltip = StatusRenderer.tooltipHtml(view);
    assertTrue(tooltip.contains("read before this failure"));
    assertTrue(tooltip.contains("Remaining credits: <b>$97.50</b>"));
    assertTrue(StatusRenderer.detailsText(view).contains("Last successful update"));
  }

  @Test
  public void authErrorNeverShowsStaleValue() {
    Snapshot snapshot = credits(72.5, 25, 100.0, null);
    RequestError error = new RequestError(RequestError.Kind.AUTH, "ollama.com rejected the API key (HTTP 401/403).");
    View view = new View.Failed(error, snapshot, FETCHED);
    assertEquals("⚠ Ollama: bad key", StatusRenderer.shortText(view).text());
    assertFalse(StatusRenderer.tooltipHtml(view).contains("read before this failure"));
    assertTrue(StatusRenderer.detailsText(view).contains("No data to show"));
  }

  @Test
  public void failuresWithoutPreviousValueShowShortReason() {
    assertEquals("⚠ Ollama: offline", shortErrorFor(new RequestError(RequestError.Kind.NETWORK, "offline")));
    assertEquals("⚠ Ollama: rate limited", shortErrorFor(new RequestError(RequestError.Kind.RATE_LIMIT, "slow")));
    assertEquals("⚠ Ollama: HTTP 500", shortErrorFor(new RequestError(RequestError.Kind.HTTP, "500", 500, null, null)));
    assertEquals("⚠ Ollama: bad data", shortErrorFor(new RequestError(RequestError.Kind.PARSE, "bad json")));
  }

  private static String shortErrorFor(RequestError error) {
    return StatusRenderer.shortText(new View.Failed(error, null, null)).text();
  }

  private static void assertNotNullUsed(StatusRenderer.ShortText text) {
    assertTrue(text.used() != null && text.used() > 0.0);
  }

  @Test
  public void creditsTooltipShowsBreakdownSpendAndReset() {
    Spend spend = new Spend(16.80911, "7d", Instant.parse("2026-09-30T00:00:00Z"), FETCHED);
    String tooltip = StatusRenderer.tooltipHtml(new View.Ok(credits(72.5, 25, 100.0, spend)));
    assertTrue(tooltip.contains("Remaining credits: <b>$97.50</b>"));
    assertTrue(tooltip.contains("Included: $72.50 of $100.00"));
    assertTrue(tooltip.contains("Purchased: $25.00"));
    assertTrue(tooltip.contains("Plan used: 28%"));
    assertTrue(tooltip.contains("Resets: 15-Oct-2026 09:30 UTC"));
    assertTrue(tooltip.contains("Spent over the last 7d: $16.81"));
    assertTrue(tooltip.contains("Updated 22-Oct-2026 13:54 UTC"));
  }

  @Test
  public void legacyTooltipShowsEveryWindow() {
    String tooltip = StatusRenderer.tooltipHtml(new View.Ok(percent(null)));
    assertTrue(tooltip.contains("Remaining monthly window: <b>80%</b>"));
    assertTrue(tooltip.contains("Session: 75% left (25% used)"));
    assertTrue(tooltip.contains("Weekly: 40% left (60% used)"));
    assertTrue(tooltip.contains("Monthly: 80% left (20% used)"));
    assertTrue(tooltip.contains("Monthly resets: 31-Oct-2026 00:00 UTC"));
  }

  @Test
  public void spendIsAbsentFromTooltipWhenRequestFailed() {
    String tooltip = StatusRenderer.tooltipHtml(new View.Ok(credits(72.5, 0, 100.0, null)));
    assertFalse(tooltip.contains("Spent over"));
    assertTrue(tooltip.contains("Remaining credits"));
  }

  @Test
  public void detailsTextShowsBreakdownAndSpend() {
    Spend spend = new Spend(16.80911, "7d", null, null);
    String details = StatusRenderer.detailsText(new View.Ok(credits(72.5, 25, 100.0, spend)));
    assertTrue(details.contains("Remaining credits: $97.50"));
    assertTrue(details.contains("Included: $72.50 of $100.00"));
    assertTrue(details.contains("Purchased: $25.00"));
    assertTrue(details.contains("Plan used: 28%"));
    assertTrue(details.contains("Spent over the last 7d: $16.81"));
    assertTrue(details.contains("Updated: 22-Oct-2026 13:54 UTC"));
  }

  @Test
  public void tooltipEscapesErrorHtml() {
    RequestError error = new RequestError(RequestError.Kind.NETWORK, "<script>alert(1)</script>");
    String tooltip = StatusRenderer.tooltipHtml(new View.Failed(error, null, null));
    assertFalse(tooltip.contains("<script>"));
    assertTrue(tooltip.contains("&lt;script&gt;"));
  }

  @Test
  public void rawDumpListsResponsesWithoutSecrets() {
    RawResponse first = new RawResponse("https://ollama.com/api/balance", 200, "{\"ok\":true}", FETCHED);
    RawResponse second = new RawResponse("https://ollama.com/api/usage", 429, "{\"error\":\"slow\"}", FETCHED);
    String dump = StatusRenderer.rawDump(List.of(first, second));
    assertTrue(dump.contains("Raw responses, most recent first. The API key is not included."));
    assertTrue(dump.contains("https://ollama.com/api/balance"));
    assertTrue(dump.contains("HTTP 200 at 2026-10-22T13:54:37Z"));
    assertTrue(dump.contains("{\"ok\":true}"));
    assertTrue(dump.contains("---"));
    assertTrue(dump.contains("https://ollama.com/api/usage"));
    assertFalse(dump.contains("Authorization"));
  }

  @Test
  public void rawDumpOfEmptyListIsJustHeader() {
    assertEquals(
        "Raw responses, most recent first. The API key is not included.\n\n",
        StatusRenderer.rawDump(List.of()));
  }
}
