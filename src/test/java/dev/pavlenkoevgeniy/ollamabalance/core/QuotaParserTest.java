package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public class QuotaParserTest {
  // The money branch, as docs/ollama.com/api/balance documents it for new plans.
  private static final String CREDITS_BODY = """
      {"included":{"balance_usd":72.5,"allowance_usd":100,
       "period":{"from":"2026-09-15T09:30:00Z","until":"2026-10-15T09:30:00Z"}},
       "purchased":{"balance_usd":25}}
      """;

  // The legacy branch. Note it carries `purchased` too, and no `balance_usd`
  // under `included` — the field that decides which branch we are on.
  private static final String PERCENT_BODY = """
      {"included":{
         "session":{"remaining_percent":75,"resets_at":"2026-10-01T07:00:00Z"},
         "weekly":{"remaining_percent":40,"resets_at":"2026-10-05T00:00:00Z"}},
       "purchased":{"balance_usd":25}}
      """;

  private static Quota parse(String json) throws RequestError {
    return QuotaParser.parseBalance(Json.parse(json), null);
  }

  private static CreditsQuota creditsFrom(String json) throws RequestError {
    Quota quota = parse(json);
    assertTrue(quota instanceof CreditsQuota);
    return (CreditsQuota) quota;
  }

  private static RequestError failure(String json) {
    try {
      parse(json);
      fail("Expected RequestError");
      return null;
    } catch (RequestError error) {
      return error;
    }
  }

  @Test
  public void creditsBranchRemainingIsIncludedPlusPurchased() throws Exception {
    CreditsQuota quota = creditsFrom(CREDITS_BODY);
    assertEquals(97.5, QuotaParser.remainingUsd(quota), 0.0);
    assertNotNull(quota.periodEnd());
    assertEquals("2026-10-15T09:30:00Z", quota.periodEnd().toString());
  }

  @Test
  public void creditsBranchPlanShareDrivesColourNotTopUps() throws Exception {
    CreditsQuota quota = creditsFrom(CREDITS_BODY);
    assertEquals(0.275, QuotaParser.usedFraction(quota), 1e-9);
  }

  @Test
  public void legacyBranchRemainingPercentCountsWhatIsLeft() throws Exception {
    Quota quota = parse(PERCENT_BODY);
    assertTrue(quota instanceof PercentQuota);
    PercentQuota percent = (PercentQuota) quota;
    QuotaWindow weekly = percent.windows().stream().filter(w -> w.name() == WindowName.WEEKLY).findFirst().orElseThrow();
    QuotaWindow session = percent.windows().stream().filter(w -> w.name() == WindowName.SESSION).findFirst().orElseThrow();
    assertEquals(0.6, weekly.used(), 1e-9);
    assertEquals(0.25, session.used(), 1e-9);
    assertEquals("2026-10-05T00:00:00Z", weekly.resetsAt().toString());
  }

  @Test
  public void legacyPurchasedBalanceDoesNotHijackMoneyBranch() throws Exception {
    assertTrue(parse(PERCENT_BODY) instanceof PercentQuota);
  }

  @Test
  public void legacyWithoutMonthlyFallsBackToWeekly() throws Exception {
    PercentQuota quota = (PercentQuota) parse(PERCENT_BODY);
    assertEquals(WindowName.WEEKLY, QuotaParser.primaryWindow(quota.windows()).name());
  }

  @Test
  public void numbersSentAsStringsAreAccepted() throws Exception {
    CreditsQuota quota = creditsFrom("{\"included\":{\"balance_usd\":\"72.5\",\"allowance_usd\":\"100\"}}");
    assertEquals(72.5, QuotaParser.remainingUsd(quota), 0.0);
  }

  @Test
  public void planWithNoAllowanceYieldsNoColourBasis() throws Exception {
    Quota quota = parse("{\"included\":{\"balance_usd\":0,\"allowance_usd\":0}}");
    assertNull(QuotaParser.usedFraction(quota));
  }

  @Test
  public void unusableBalanceUsdIsNamedNotSilentlyDropped() {
    RequestError error = failure("{\"included\":{\"balance_usd\":null,\"allowance_usd\":100}}");
    assertEquals(RequestError.Kind.PARSE, error.kind);
    assertTrue(error.getMessage().contains("included.balance_usd"));
    assertTrue(error.getMessage().contains("null"));
  }

  @Test
  public void missingIncludedNamesTopLevelKeys() {
    RequestError error = failure("{\"limits\":{\"monthly\":{\"usage\":0.12}}}");
    assertTrue(error.getMessage().contains("`limits`"));
  }

  @Test
  public void retiredUsageFieldIsNamedExactly() {
    RequestError error = failure("{\"included\":{\"monthly\":{\"usage\":0.12}}}");
    assertTrue(error.getMessage().contains("no `remaining_percent`"));
    assertTrue(error.getMessage().contains("`usage`"));
  }

  @Test
  public void remainingPercentOutsideRangeIsNamedWithItsValue() {
    RequestError error = failure("{\"included\":{\"session\":{\"remaining_percent\":150}}}");
    assertTrue(error.getMessage().contains("session"));
    assertTrue(error.getMessage().contains("150"));
  }

  @Test
  public void nonObjectBodyIsNamed() {
    RequestError error = failure("[1,2]");
    assertTrue(error.getMessage().contains("an array of 2"));
  }
}
