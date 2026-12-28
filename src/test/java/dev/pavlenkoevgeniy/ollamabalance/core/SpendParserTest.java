package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public class SpendParserTest {
  private static final String USAGE_BODY = """
      {"range":"7d","scope":"self","granularity":"day",
       "from":"2026-09-30T00:00:00Z","until":"2026-10-07T20:27:08Z",
       "totals":{"request_count":4846,"usage_usd":16.80911,"input_tokens":442218472},
       "buckets":[{"from":"2026-09-30T00:00:00Z","until":"2026-10-01T00:00:00Z","usage_usd":3.16299}]}
      """;

  private static RequestError failure(String json) {
    try {
      SpendParser.parseSpend(Json.parse(json), null);
      fail("Expected RequestError");
      return null;
    } catch (RequestError error) {
      return error;
    }
  }

  @Test
  public void readsTotalsUsageUsdAlongWithRangeLabel() throws Exception {
    Spend spend = SpendParser.parseSpend(Json.parse(USAGE_BODY), null);
    assertEquals(16.80911, spend.usd(), 1e-9);
    assertEquals("7d", spend.range());
    assertEquals("2026-09-30T00:00:00Z", spend.from().toString());
  }

  @Test
  public void responseWithoutTotalsNamesKeysItSaw() {
    RequestError error = failure("{\"buckets\":[]}");
    assertEquals(RequestError.Kind.PARSE, error.kind);
    assertTrue(error.getMessage().contains("`buckets`"));
  }

  @Test
  public void absentUsageUsdIsNamedRatherThanReadAsZero() {
    RequestError error = failure("{\"totals\":{\"request_count\":12}}");
    assertTrue(error.getMessage().contains("totals.usage_usd"));
    assertTrue(error.getMessage().contains("absent"));
  }

  @Test
  public void nonNumericUsageUsdIsNamed() {
    RequestError error = failure("{\"totals\":{\"usage_usd\":\"many\"}}");
    assertTrue(error.getMessage().contains("totals.usage_usd"));
    assertTrue(error.getMessage().contains("\"many\""));
  }
}
