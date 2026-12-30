# Proposal

## Why

Three usability issues remain after the previous release: the poll-interval spinner stretches across the settings panel, the status-bar tooltip has a redundant footer hint about clicking the widget, and the widget menu has no shortcut to the Ollama dashboard.

## What Changes

- Keep the poll-interval spinner at its natural width next to its label instead of stretching it across the settings panel.
- Remove the bottom "Click the status bar item for: Update now · Set API key… · Copy raw response" line from the status-bar tooltip.
- Add an "Ollama dashboard" action to the status-bar widget popup menu (and Tools menu) that opens `https://ollama.com/dashboard` in the system browser.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `quota-indicator`: tooltip has no click-action footer; plugin actions include "Ollama dashboard" opening `https://ollama.com/dashboard`.
- `quota-polling`: settings screen keeps the poll-interval spinner at its preferred width beside the label.

## Impact

- Platform layer: `OllamaBalanceConfigurable`, new dashboard action, `plugin.xml` menu wiring.
- Core rendering: `StatusRenderer.tooltipHtml`.
- Specs: `quota-indicator` and `quota-polling` deltas.
