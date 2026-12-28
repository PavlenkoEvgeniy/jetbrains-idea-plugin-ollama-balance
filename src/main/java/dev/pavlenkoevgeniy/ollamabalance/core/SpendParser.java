package dev.pavlenkoevgeniy.ollamabalance.core;

// Client and parser for `GET /api/usage`, which ollama.com documents as spend
// statistics rather than quota — the endpoint used to carry the quota windows,
// which is why this plugin stopped reading it for them.
//
// Decorative: a failure here must never degrade the quota indicator, so callers
// treat spend as optional and swallow its errors.

import java.util.List;
import java.util.Map;

public final class SpendParser {
  private SpendParser() {}

  public static Spend parseSpend(Object body, RawResponse raw) throws RequestError {
    Map<String, Object> totals = Json.readObject(body, "totals");
    if (totals == null) {
      List<String> keys = body instanceof Map<?, ?> map
          ? map.keySet().stream().map(String::valueOf).toList()
          : List.of();
      throw new RequestError(
          RequestError.Kind.PARSE,
          "Usage response has no `totals` object; top-level keys: " + Json.formatKeys(keys) + ".",
          null,
          null,
          raw);
    }
    Object wireUsd = Json.readField(totals, "usage_usd");
    Double usd = Json.toNumber(wireUsd);
    if (usd == null) {
      String seen = Json.hasField(totals, "usage_usd") ? Json.describe(wireUsd) : "absent";
      throw new RequestError(
          RequestError.Kind.PARSE,
          "`totals.usage_usd` is " + seen + ", expected a number.",
          null,
          null,
          raw);
    }
    Object range = Json.readField(body, "range");
    return new Spend(
        usd,
        range instanceof String ? (String) range : null,
        Json.toDate(Json.readField(body, "from")),
        Json.toDate(Json.readField(body, "until")));
  }
}
