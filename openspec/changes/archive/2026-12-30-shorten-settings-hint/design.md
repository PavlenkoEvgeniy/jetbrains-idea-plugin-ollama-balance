# Design

## Context

See `proposal.md`. The settings hint is currently a wrapping `JTextArea` with a multi-sentence explanation. The user wants it shortened to `Time interval for balance update.`

## Goals / Non-Goals

**Goals:**

- Display the exact short hint `Time interval for balance update.`
- Keep the hint from causing horizontal scrolling.

**Non-Goals:**

- Changing the spinner, label, setting, or polling behavior.

## Decisions

- Keep the wrapping `JTextArea` from the previous fix and change its text to `Time interval for balance update.`; set rows to 1 so the hint does not reserve empty lines. Keeping the wrapping component is harmless for a short line and preserves the no-horizontal-scroll guarantee if the text is localized later.
- No new tests are needed for the static string; compilation and the existing suite verify the change.

## Risks / Trade-offs

- [One-line text may still clip in an extremely narrow panel] → `JTextArea` with `lineWrap` can wrap even this sentence, and the short text is far narrower than the settings panel in normal use.
