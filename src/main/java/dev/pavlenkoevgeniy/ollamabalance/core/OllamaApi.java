package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

/** Client for the two allowed ollama.com endpoints. */
public final class OllamaApi {
  public static final String BALANCE_URL = "https://ollama.com/api/balance";
  public static final String USAGE_URL = "https://ollama.com/api/usage";

  private final HttpTransport transport;

  public OllamaApi() {
    this(new HttpClientTransport());
  }

  public OllamaApi(HttpTransport transport) {
    this.transport = transport;
  }

  public QuotaSnapshot fetchQuota(String apiKey) throws RequestError {
    HttpLayer.Fetched fetched = HttpLayer.getJson(BALANCE_URL, apiKey, transport);
    return new QuotaSnapshot(QuotaParser.parseBalance(fetched.body(), fetched.raw()), fetched.raw(), Instant.now());
  }

  public SpendSnapshot fetchSpend(String apiKey) throws RequestError {
    HttpLayer.Fetched fetched = HttpLayer.getJson(USAGE_URL, apiKey, transport);
    return new SpendSnapshot(SpendParser.parseSpend(fetched.body(), fetched.raw()), fetched.raw(), Instant.now());
  }
}
