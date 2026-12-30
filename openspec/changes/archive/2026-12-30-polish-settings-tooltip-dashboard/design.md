# Design

## Context

See `proposal.md`. The settings row uses `BorderLayout` with the spinner in `CENTER`, which stretches it to fill the panel. `StatusRenderer.tooltipHtml` appends a footer line listing click actions. Plugin actions are registered in `plugin.xml` under `OllamaBalance.Popup` and `OllamaBalance.Menu`.

## Goals / Non-Goals

**Goals:**

- Give the spinner its natural width in the settings panel.
- Remove the tooltip footer line.
- Add an "Ollama dashboard" action that opens `https://ollama.com/dashboard`.

**Non-Goals:**

- Changing the settings storage, polling logic, or other actions.
- Adding authentication or embedding the dashboard inside the IDE.

## Decisions

- **Use a left-aligned `FlowLayout` for the settings row.** The label and spinner keep their preferred sizes and the spinner stays next to the label. `BorderLayout.CENTER` was rejected because it stretches the spinner, and `BoxLayout` was rejected because `JSpinner`'s maximum size lets it grow there too.
- **Delete the tooltip footer line entirely.** The menu itself shows the available actions; repeating them in the tooltip adds noise.
- **Add `OpenDashboardAction` using `BrowserUtil.browse`.** It is a `DumbAwareAction` registered in both the popup and Tools menu, placed after "Show Details" and before "Copy Raw Response" to keep the menu order stable. Using the platform browser utility respects the IDE's configured browser.

## Risks / Trade-offs

- [Browser unavailable in headless/test environments] → The action only invokes `BrowserUtil.browse` on user click; no change to polling or startup.
- [Menu ordering depends on relative anchors] → Update the `Copy Raw Response` anchor to point at the new dashboard action so the order is explicit.
