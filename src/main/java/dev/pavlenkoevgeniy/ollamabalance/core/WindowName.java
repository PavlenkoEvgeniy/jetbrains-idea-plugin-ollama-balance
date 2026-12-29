package dev.pavlenkoevgeniy.ollamabalance.core;

import java.util.List;

public enum WindowName {
  MONTHLY("monthly", "Monthly"),
  WEEKLY("weekly", "Weekly"),
  SESSION("session", "Session (5 hours)");

  /** Priority order for the value shown in the status bar. */
  public static final List<WindowName> ORDER = List.of(MONTHLY, WEEKLY, SESSION);

  public final String wireName;
  public final String label;

  WindowName(String wireName, String label) {
    this.wireName = wireName;
    this.label = label;
  }
}
