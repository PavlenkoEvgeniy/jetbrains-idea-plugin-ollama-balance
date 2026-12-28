package dev.pavlenkoevgeniy.ollamabalance.core;

import java.util.List;

/** Legacy branch: the plan exposes windows of remaining share instead of money. */
public record PercentQuota(List<QuotaWindow> windows) implements Quota {
  public PercentQuota {
    windows = List.copyOf(windows);
  }
}
