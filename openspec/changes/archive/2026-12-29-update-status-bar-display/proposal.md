# Proposal

## Why

On legacy plans the status bar currently shows the remaining percentage, while ollama.com shows the used percentage; the inverted polarity makes the same account look nearly full when it is nearly exhausted. The status bar also repeats the word "Ollama" next to a generic cloud glyph instead of using the Ollama icon, and the hover tooltip does not surface the 5-hour session percentage as clearly as the details dialog does.

## What Changes

- Legacy plans show the **used** percentage in the status bar instead of the remaining percentage, matching ollama.com.
- The legacy tooltip and details show every window — including the 5-hour session window — as a used percentage, so the 5-hour figure is visible on hover.
- The status-bar value is prefixed by the ollama.com favicon icon for all plans and states; the redundant word "Ollama" and the cloud/key glyphs are removed from the widget text.
- Documentation and specs are updated for the changed display polarity, tooltip content, and widget presentation.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `quota-indicator`: legacy status-bar value displays used percentage; tooltip and details show used percentages for all windows including the 5-hour session window; status-bar text no longer contains the word "Ollama" and the widget uses the Ollama icon.
- `api-key-management`: the no-key state no longer includes the word "Ollama" in the status-bar text.

## Impact

- Core rendering: `StatusRenderer`, `WindowName` labels, and tests.
- Platform layer: `OllamaBalanceStatusBarWidget` sets an icon on its `JLabel`.
- Resources: favicon icon files under `src/main/resources/icons/`.
- Docs: `README.md`, `GLOSSARY.md`.
