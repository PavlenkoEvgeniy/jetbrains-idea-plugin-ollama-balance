package dev.pavlenkoevgeniy.ollamabalance.core;

import static org.junit.Assert.assertEquals;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import org.junit.Test;

public class FormatTest {
  @Test
  public void momentRendersDayEnglishMonthAndUtcTime() {
    assertEquals("22-Oct-2026 13:54 UTC", Format.moment(Instant.parse("2026-10-22T13:54:37Z")));
  }

  @Test
  public void momentPadsDayHourAndMinute() {
    assertEquals("05-Jan-2026 04:07 UTC", Format.moment(Instant.parse("2026-01-05T04:07:00Z")));
  }

  @Test
  public void momentNamesEveryMonthFromFixedTable() {
    List<String> months = List.of("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec");
    for (int index = 0; index < months.size(); index++) {
      Instant instant = ZonedDateTime.of(2026, index + 1, 15, 12, 0, 0, 0, ZoneOffset.UTC).toInstant();
      assertEquals("15-" + months.get(index) + "-2026 12:00 UTC", Format.moment(instant));
    }
  }

  @Test
  public void momentPrintsUtcCalendarDayNotMachineZone() {
    assertEquals("21-Oct-2026 22:30 UTC", Format.moment(Instant.parse("2026-10-21T22:30:00Z")));
  }

  @Test
  public void momentSurvivesMidnightAndMonthYearBoundaries() {
    assertEquals("01-Nov-2026 00:00 UTC", Format.moment(Instant.parse("2026-11-01T00:00:00Z")));
    assertEquals("31-Dec-2026 23:59 UTC", Format.moment(Instant.parse("2026-12-31T23:59:00Z")));
  }

  @Test
  public void momentDropsSecondsRatherThanRoundingMinuteUp() {
    assertEquals("22-Oct-2026 13:54 UTC", Format.moment(Instant.parse("2026-10-22T13:54:59Z")));
  }

  @Test
  public void moneyAndPercentStayFreeOfLocaleSeparators() {
    assertEquals("$1234.50", Format.money(1234.5));
    assertEquals("$97.50", Format.money(97.5));
    assertEquals("76%", Format.percent(0.755));
  }
}
