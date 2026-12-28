package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Format {
  private static final DateTimeFormatter UTC_MOMENT =
      DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneOffset.UTC);

  private Format() {}

  public static String windowLabel(WindowName name) {
    return name.label;
  }

  /**
   * Dollars with a fixed two decimals and no locale formatting: a status bar is
   * narrow, and a separator that changes with the machine's locale makes the item
   * jump around.
   */
  public static String money(double usd) {
    return String.format(Locale.ROOT, "$%.2f", usd);
  }

  public static String percent(double fraction) {
    return Math.round(fraction * 100) + "%";
  }

  /**
   * An instant as {@code 22-Oct-2026 13:54 UTC}, never through the machine's
   * time zone. The wire instant is UTC and the provider defines reset
   * boundaries in UTC, so rendering it in a local zone could move it to another
   * day.
   */
  public static String moment(Instant instant) {
    return UTC_MOMENT.format(instant);
  }
}
