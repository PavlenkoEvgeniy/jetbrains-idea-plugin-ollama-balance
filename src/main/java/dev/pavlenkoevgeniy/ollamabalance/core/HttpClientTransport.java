package dev.pavlenkoevgeniy.ollamabalance.core;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Production transport backed by JDK {@link HttpClient}. */
public final class HttpClientTransport implements HttpTransport {
  private final HttpClient client = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(10))
      .followRedirects(HttpClient.Redirect.NORMAL)
      .build();

  @Override
  public TransportResponse get(String url, String apiKey) throws Exception {
    HttpRequest request = HttpRequest.newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(20))
        .header("Authorization", "Bearer " + apiKey)
        .header("Accept", "application/json")
        .GET()
        .build();
    HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    String retryAfter = response.headers().firstValue("Retry-After").orElse(null);
    return new TransportResponse(response.statusCode(), response.body(), retryAfter);
  }
}
