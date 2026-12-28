package dev.pavlenkoevgeniy.ollamabalance.core;

// Client and defensive parser for `GET /api/balance` — the documented source of
// the account's remaining credits.
//
// The response is a oneOf of two mutually exclusive branches: money (new
// plans) and remaining percentages (legacy plans). Both are normalised into the
// domain unit — `used`, the 0..1 fraction of the quota spent — exactly once,
// here, at the wire boundary. Nothing downstream ever sees a wire value.

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class QuotaParser {
  private QuotaParser() {}

  public static Quota parseBalance(Object body, RawResponse raw) throws RequestError {
    if (!Json.isObject(body)) {
      throw new RequestError(
          RequestError.Kind.PARSE,
          "Balance response is not a JSON object, it is " + Json.describe(body) + ".",
          null,
          null,
          raw);
    }

    Map<String, Object> included = Json.readObject(body, "included");
    if (included == null) {
      List<String> keys = body instanceof Map<?, ?> map
          ? map.keySet().stream().map(String::valueOf).toList()
          : List.of();
      throw new RequestError(
          RequestError.Kind.PARSE,
          "Balance response has no `included` object; top-level keys: " + Json.formatKeys(keys) + ".",
          null,
          null,
          raw);
    }

    CreditsQuota credits = parseCredits(included, body, raw);
    if (credits != null) return credits;

    List<QuotaWindow> windows = parsePercentWindows(included);
    if (!windows.isEmpty()) return new PercentQuota(windows);

    throw new RequestError(RequestError.Kind.PARSE, describeUnusable(included), null, null, raw);
  }

  /**
   * Fraction of the quota spent, 0..1 — the single number every threshold and
   * colour is computed from. Null when the response carries no basis for it
   * (a plan with no allowance), in which case the item is simply not coloured.
   */
  public static Double usedFraction(Quota quota) {
    if (quota instanceof PercentQuota percent) {
      QuotaWindow primary = primaryWindow(percent.windows());
      return primary == null ? null : primary.used();
    }
    CreditsQuota credits = (CreditsQuota) quota;
    Double allowance = credits.allowanceUsd();
    if (allowance == null || allowance <= 0) return null;
    // Deliberately the plan's share only: purchased credits extend what can be
    // spent, but they are not part of the allowance, and counting them here
    // would keep the red threshold from ever firing for someone who bought
    // top-ups.
    return Json.clamp01(1 - credits.includedUsd() / allowance);
  }

  /** Credits left in dollars: included plus unexpired purchased. */
  public static double remainingUsd(CreditsQuota quota) {
    return quota.includedUsd() + quota.purchasedUsd();
  }

  /** The window shown in the status bar: the first of monthly/weekly/session present. */
  public static QuotaWindow primaryWindow(List<QuotaWindow> windows) {
    for (WindowName name : WindowName.ORDER) {
      for (QuotaWindow window : windows) {
        if (window.name() == name) return window;
      }
    }
    return null;
  }

  private static CreditsQuota parseCredits(
      Map<String, Object> included, Object body, RawResponse raw) throws RequestError {
    if (!Json.hasField(included, "balance_usd")) return null; // not the money branch

    Object wireIncluded = Json.readField(included, "balance_usd");
    Double includedUsd = Json.toNumber(wireIncluded);
    if (includedUsd == null) {
      throw new RequestError(
          RequestError.Kind.PARSE,
          "`included.balance_usd` is " + Json.describe(wireIncluded) + ", expected a number.",
          null,
          null,
          raw);
    }

    Object purchased = Json.readObject(body, "purchased");
    Double purchasedUsd = Json.toNumber(Json.readField(purchased, "balance_usd"));
    Object period = Json.readObject(included, "period");
    return new CreditsQuota(
        includedUsd,
        purchasedUsd == null ? 0.0 : purchasedUsd,
        Json.toNumber(Json.readField(included, "allowance_usd")),
        Json.toDate(Json.readField(period, "until")));
  }

  /** `remaining_percent` counts what is *left*, so the polarity flips here. */
  private static List<QuotaWindow> parsePercentWindows(Map<String, Object> included) {
    List<QuotaWindow> windows = new ArrayList<>();
    for (WindowName name : WindowName.ORDER) {
      Map<String, Object> entry = Json.readObject(included, name.wireName);
      if (entry == null) continue;
      Double remainingPercent = Json.toNumber(Json.readField(entry, "remaining_percent"));
      if (remainingPercent == null || remainingPercent < 0 || remainingPercent > 100) continue;
      windows.add(new QuotaWindow(
          name,
          Json.clamp01(1 - remainingPercent / 100.0),
          Json.toDate(Json.readField(entry, "resets_at"))));
    }
    return windows;
  }

  /** Says what was actually found, so a shape change is a diagnosis and not a riddle. */
  private static String describeUnusable(Map<String, Object> included) {
    List<WindowName> present = new ArrayList<>();
    for (WindowName name : WindowName.ORDER) {
      if (Json.readObject(included, name.wireName) != null) present.add(name);
    }
    if (present.isEmpty()) {
      return "Balance response carries neither credits (`included.balance_usd`) nor usage windows; "
          + "`included` keys: " + Json.formatKeys(included.keySet()) + ".";
    }
    List<String> reasons = new ArrayList<>();
    for (WindowName name : present) {
      Map<String, Object> entry = Json.readObject(included, name.wireName);
      Object value = Json.readField(entry, "remaining_percent");
      if (value == null && !Json.hasField(entry, "remaining_percent")) {
        reasons.add(name.wireName + ": no `remaining_percent` (keys: "
            + Json.formatKeys(entry.keySet()) + ")");
      } else {
        reasons.add(name.wireName + ": `remaining_percent` is " + Json.describe(value) + ", expected 0..100");
      }
    }
    return "Balance response has usage windows, but none usable — " + String.join("; ", reasons) + ".";
  }
}
