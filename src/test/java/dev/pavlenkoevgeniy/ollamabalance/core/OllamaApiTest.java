package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class OllamaApiTest {
  @Test
  public void fetchQuotaAndSpendUseOnlyTheTwoAllowedEndpoints() throws Exception {
    List<String> urls = new ArrayList<>();
    HttpTransport transport = (url, key) -> {
      urls.add(url);
      assertEquals("secret", key);
      if (url.equals(OllamaApi.BALANCE_URL)) {
        return new HttpTransport.TransportResponse(
            200,
            "{\"included\":{\"balance_usd\":72.5,\"allowance_usd\":100},\"purchased\":{\"balance_usd\":25}}",
            null);
      }
      if (url.equals(OllamaApi.USAGE_URL)) {
        return new HttpTransport.TransportResponse(200, "{\"range\":\"7d\",\"totals\":{\"usage_usd\":16.8}}", null);
      }
      throw new AssertionError("Unexpected URL: " + url);
    };

    OllamaApi api = new OllamaApi(transport);
    QuotaSnapshot quota = api.fetchQuota("secret");
    SpendSnapshot spend = api.fetchSpend("secret");

    assertEquals(97.5, QuotaParser.remainingUsd((CreditsQuota) quota.quota()), 0.0);
    assertEquals(16.8, spend.spend().usd(), 1e-9);
    assertEquals(List.of(OllamaApi.BALANCE_URL, OllamaApi.USAGE_URL), urls);
    assertTrue(urls.stream().allMatch(url -> url.startsWith("https://ollama.com/api/")));
  }
}
