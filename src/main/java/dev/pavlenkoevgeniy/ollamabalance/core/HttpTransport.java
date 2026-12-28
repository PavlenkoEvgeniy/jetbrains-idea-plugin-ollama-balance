package dev.pavlenkoevgeniy.ollamabalance.core;

/**
 * The tiny HTTP seam used by {@link HttpLayer}. Tests substitute a canned
 * response; production uses {@link HttpClientTransport}.
 */
@FunctionalInterface
public interface HttpTransport {
  TransportResponse get(String url, String apiKey) throws Exception;

  record TransportResponse(int status, String body, String retryAfterHeader) {}
}
