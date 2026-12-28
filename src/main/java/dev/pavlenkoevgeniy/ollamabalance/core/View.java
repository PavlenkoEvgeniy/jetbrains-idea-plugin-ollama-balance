package dev.pavlenkoevgeniy.ollamabalance.core;

import java.time.Instant;

/** Everything the status bar, tooltip and details dialog need to render one state. */
public interface View {
  record Ok(Snapshot snapshot) implements View {}

  record NoKey(Instant lastUpdated) implements View {}

  record Failed(RequestError error, Snapshot lastSnapshot, Instant lastUpdated) implements View {}
}
