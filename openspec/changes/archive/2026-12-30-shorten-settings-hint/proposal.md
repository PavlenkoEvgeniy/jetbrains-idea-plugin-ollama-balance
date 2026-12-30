# Proposal

## Why

The settings explanation for the poll interval is still too long for the settings panel. The user asked to shorten it to a single short sentence: `Time interval for balance update.`

## What Changes

- Replace the multi-sentence poll-interval hint in the plugin settings with the short text `Time interval for balance update.`
- Keep the wrapping text component so the settings screen never introduces horizontal scrolling.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `quota-polling`: the settings screen displays the concise poll-interval explanation `Time interval for balance update.` without horizontal scrolling.

## Impact

- Platform layer: `OllamaBalanceConfigurable` hint text and row count.
- OpenSpec: `quota-polling` spec delta.
