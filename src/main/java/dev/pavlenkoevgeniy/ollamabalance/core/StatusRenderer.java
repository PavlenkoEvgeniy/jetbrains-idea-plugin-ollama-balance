package dev.pavlenkoevgeniy.ollamabalance.core;

import java.util.List;

/** Pure rendering of a {@link View}: status bar text, HTML tooltip and details text. */
public final class StatusRenderer {
  /** Marked on a value that is still shown while the API is unreachable. */
  public static final String STALE_MARK = " ⚠";

  private StatusRenderer() {}

  public record ShortText(String text, Double used) {}

  public enum Tone {
    NORMAL,
    WARNING,
    DANGER
  }

  /**
   * Errors that mean there is nothing to show, not even a stale value: a
   * rejected key produces no reading at all, whereas a network or parsing
   * failure produces a reading that is merely old.
   */
  public static boolean isFatal(RequestError.Kind kind) {
    return kind == RequestError.Kind.AUTH;
  }

  public static Tone tone(Double used) {
    if (used == null) return Tone.NORMAL;
    if (used >= 0.9) return Tone.DANGER;
    if (used >= 0.5) return Tone.WARNING;
    return Tone.NORMAL;
  }

  public static String shortError(RequestError error) {
    switch (error.kind) {
      case AUTH:
        return "bad key";
      case NETWORK:
        return "offline";
      case RATE_LIMIT:
        return "rate limited";
      case HTTP:
        return "HTTP " + (error.status == null ? "?" : error.status);
      case PARSE:
      default:
        return "bad data";
    }
  }

  public static ShortText shortText(View view) {
    if (view instanceof View.Ok ok) {
      return new ShortText(valueText(ok.snapshot()), usedFraction(ok.snapshot()));
    }
    if (view instanceof View.NoKey) {
      return new ShortText("🔑 Ollama: no key", null);
    }
    View.Failed failed = (View.Failed) view;
    if (isFatal(failed.error().kind) || failed.lastSnapshot() == null) {
      return new ShortText("⚠ Ollama: " + shortError(failed.error()), null);
    }
    return new ShortText(
        valueText(failed.lastSnapshot()) + STALE_MARK,
        usedFraction(failed.lastSnapshot()));
  }

  private static Double usedFraction(Snapshot snapshot) {
    return QuotaParser.usedFraction(snapshot.quota().quota());
  }

  private static String valueText(Snapshot snapshot) {
    Quota quota = snapshot.quota().quota();
    if (quota instanceof CreditsQuota credits) {
      return "☁ Ollama " + Format.money(QuotaParser.remainingUsd(credits));
    }
    PercentQuota percent = (PercentQuota) quota;
    QuotaWindow primary = QuotaParser.primaryWindow(percent.windows());
    return primary == null
        ? "☁ Ollama —"
        : "☁ Ollama " + Format.percent(1 - primary.used());
  }

  public static String tooltipHtml(View view) {
    StringBuilder html = new StringBuilder();
    html.append("<html><body><b>Ollama Balance</b><br><br>");

    if (view instanceof View.NoKey) {
      html.append("No API key set. Create one at https://ollama.com/settings/keys, then run ")
          .append("Set API Key… from the status bar menu or Tools | Ollama Balance.");
    } else if (view instanceof View.Failed failed) {
      html.append("⚠ ").append(escapeHtml(failed.error().getMessage()));
      if (failed.lastSnapshot() != null && !isFatal(failed.error().kind)) {
        html.append("<br><br>The value below was read before this failure.<br>");
        appendQuotaHtml(html, failed.lastSnapshot());
        appendSpendHtml(html, failed.lastSnapshot());
      }
      appendUpdatedHtml(html, "Last successful update:", failed.lastUpdated());
    } else {
      View.Ok ok = (View.Ok) view;
      appendQuotaHtml(html, ok.snapshot());
      appendSpendHtml(html, ok.snapshot());
      appendUpdatedHtml(html, "Updated", ok.snapshot().quota().fetchedAt());
    }

    html.append("<br><br>Click the status bar item for: Update now · Set API key… · Copy raw response");
    html.append("</body></html>");
    return html.toString();
  }

  public static String detailsText(View view) {
    StringBuilder text = new StringBuilder();
    if (view instanceof View.NoKey) {
      text.append("No API key set.\n")
          .append("Create one at https://ollama.com/settings/keys, then run Ollama Balance: Set API Key…");
      return text.toString();
    }
    if (view instanceof View.Failed failed) {
      text.append("⚠ ").append(failed.error().getMessage()).append('\n');
      if (failed.lastSnapshot() != null && !isFatal(failed.error().kind)) {
        text.append("\nThe value below was read before this failure.\n\n");
        appendQuotaText(text, failed.lastSnapshot());
        appendSpendText(text, failed.lastSnapshot());
      } else {
        text.append("\nNo data to show.\n");
      }
      appendUpdatedText(text, "Last successful update:", failed.lastUpdated());
      return text.toString().trim();
    }
    View.Ok ok = (View.Ok) view;
    appendQuotaText(text, ok.snapshot());
    appendSpendText(text, ok.snapshot());
    appendUpdatedText(text, "Updated:", ok.snapshot().quota().fetchedAt());
    return text.toString().trim();
  }

  public static String rawDump(List<RawResponse> remembered) {
    StringBuilder text = new StringBuilder();
    text.append("Raw responses, most recent first. The API key is not included.\n\n");
    for (int i = 0; i < remembered.size(); i++) {
      RawResponse raw = remembered.get(i);
      if (i > 0) text.append("\n\n---\n\n");
      text.append(raw.url()).append('\n')
          .append("HTTP ").append(raw.status()).append(" at ").append(raw.receivedAt()).append("\n\n")
          .append(raw.body());
    }
    return text.toString();
  }

  private static void appendQuotaHtml(StringBuilder html, Snapshot snapshot) {
    Quota quota = snapshot.quota().quota();
    if (quota instanceof CreditsQuota credits) {
      String allowance = credits.allowanceUsd() == null
          ? ""
          : " of " + Format.money(credits.allowanceUsd());
      html.append("Remaining credits: <b>").append(Format.money(QuotaParser.remainingUsd(credits)))
          .append("</b><br>");
      html.append("- Included: ").append(Format.money(credits.includedUsd())).append(allowance).append("<br>");
      if (credits.purchasedUsd() > 0) {
        html.append("- Purchased: ").append(Format.money(credits.purchasedUsd())).append("<br>");
      }
      Double used = QuotaParser.usedFraction(credits);
      if (used != null) {
        html.append("- Plan used: ").append(Format.percent(used)).append("<br>");
      }
      if (credits.periodEnd() != null) {
        html.append("- Resets: ").append(Format.moment(credits.periodEnd())).append("<br>");
      }
      return;
    }
    PercentQuota percent = (PercentQuota) quota;
    QuotaWindow primary = QuotaParser.primaryWindow(percent.windows());
    if (primary == null) {
      html.append("The response carried no usage windows.<br>");
      return;
    }
    html.append("Remaining ").append(primary.name().label.toLowerCase())
        .append(" window: <b>").append(Format.percent(1 - primary.used())).append("</b><br>");
    for (QuotaWindow window : percent.windows()) {
      html.append("- ").append(window.name().label).append(": ")
          .append(Format.percent(1 - window.used())).append(" left (")
          .append(Format.percent(window.used())).append(" used)<br>");
    }
    if (primary.resetsAt() != null) {
      html.append("- ").append(primary.name().label).append(" resets: ")
          .append(Format.moment(primary.resetsAt())).append("<br>");
    }
  }

  private static void appendSpendHtml(StringBuilder html, Snapshot snapshot) {
    if (snapshot.spend() == null) return;
    String range = snapshot.spend().range() == null ? "" : " " + snapshot.spend().range();
    html.append("<br>Spent over the last").append(escapeHtml(range)).append(": ")
        .append(Format.money(snapshot.spend().usd())).append("<br>");
  }

  private static void appendUpdatedHtml(StringBuilder html, String label, java.time.Instant updated) {
    if (updated != null) {
      html.append("<br>").append(escapeHtml(label)).append(" ").append(Format.moment(updated)).append("<br>");
    }
  }

  private static void appendQuotaText(StringBuilder text, Snapshot snapshot) {
    Quota quota = snapshot.quota().quota();
    if (quota instanceof CreditsQuota credits) {
      String allowance = credits.allowanceUsd() == null
          ? ""
          : " of " + Format.money(credits.allowanceUsd());
      text.append("Remaining credits: ").append(Format.money(QuotaParser.remainingUsd(credits))).append('\n');
      text.append("  Included: ").append(Format.money(credits.includedUsd())).append(allowance).append('\n');
      if (credits.purchasedUsd() > 0) {
        text.append("  Purchased: ").append(Format.money(credits.purchasedUsd())).append('\n');
      }
      Double used = QuotaParser.usedFraction(credits);
      if (used != null) {
        text.append("  Plan used: ").append(Format.percent(used)).append('\n');
      }
      if (credits.periodEnd() != null) {
        text.append("  Resets: ").append(Format.moment(credits.periodEnd())).append('\n');
      }
      return;
    }
    PercentQuota percent = (PercentQuota) quota;
    QuotaWindow primary = QuotaParser.primaryWindow(percent.windows());
    if (primary == null) {
      text.append("The response carried no usage windows.\n");
      return;
    }
    text.append("Remaining ").append(primary.name().label.toLowerCase())
        .append(" window: ").append(Format.percent(1 - primary.used())).append('\n');
    for (QuotaWindow window : percent.windows()) {
      text.append("  ").append(window.name().label).append(": ")
          .append(Format.percent(1 - window.used())).append(" left (")
          .append(Format.percent(window.used())).append(" used)\n");
    }
    if (primary.resetsAt() != null) {
      text.append("  ").append(primary.name().label).append(" resets: ")
          .append(Format.moment(primary.resetsAt())).append('\n');
    }
  }

  private static void appendSpendText(StringBuilder text, Snapshot snapshot) {
    if (snapshot.spend() == null) return;
    String range = snapshot.spend().range() == null ? "" : " " + snapshot.spend().range();
    text.append('\n').append("Spent over the last").append(range).append(": ")
        .append(Format.money(snapshot.spend().usd())).append('\n');
  }

  private static void appendUpdatedText(StringBuilder text, String label, java.time.Instant updated) {
    if (updated != null) {
      text.append('\n').append(label).append(' ').append(Format.moment(updated)).append('\n');
    }
  }

  private static String escapeHtml(String value) {
    if (value == null) return "";
    return value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;");
  }
}
