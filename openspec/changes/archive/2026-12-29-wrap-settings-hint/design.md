# Design

## Context

See `proposal.md`. `OllamaBalanceConfigurable.createComponent()` currently builds the hint as an HTML `JLabel` placed in `BorderLayout.NORTH`. `JLabel` with HTML does not wrap to the container width, so its preferred width equals the full sentence and the settings panel grows horizontally.

## Goals / Non-Goals

**Goals:**

- Make the hint wrap to the width available in the settings panel.
- Keep the settings UI visually consistent with the IDE label font and colours.

**Non-Goals:**

- Changing the settings layout, controls, or poll-interval behaviour.
- Adding rich-text formatting to the hint.

## Decisions

- **Use a non-editable wrapping `JTextArea` for the hint.** `setLineWrap(true)` and `setWrapStyleWord(true)` wrap at the panel width and disable horizontal scrolling. It is made transparent, non-focusable, and uses `UIUtil.getLabelFont()` / `UIUtil.getLabelForeground()` so it looks like a label. Explicit `<br>` tags in HTML were rejected because fixed breaks would still overflow in a narrow dialog and would require guessing the line length.
- **Place the hint in `BorderLayout.CENTER`.** The text component gets the available width from the panel rather than its single-line preferred width.

## Risks / Trade-offs

- [Settings panel height may grow when wrapping] → The panel is in a scrollable settings dialog and three lines fit comfortably; the trade-off is better than horizontal scrolling.
