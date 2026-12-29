# Proposal

## Why

The poll-interval explanation in the plugin settings is a single long HTML line in a `JLabel`. The settings panel does not wrap it, so the panel gets a horizontal scrollbar and the hint is hard to read.

## What Changes

- Replace the non-wrapping hint label in the settings screen with a wrapping text component so the explanation fits the available panel width without horizontal scrolling.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `quota-polling`: settings screen hint text wraps within the available panel width and does not introduce horizontal scrolling.

## Impact

- Platform layer: `OllamaBalanceConfigurable` settings UI.
- OpenSpec: `quota-polling` spec delta.
