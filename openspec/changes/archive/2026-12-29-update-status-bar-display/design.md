# Design

## Context

See `proposal.md` for motivation. The domain layer already normalises both `/api/balance` branches to the usage fraction (`QuotaParser.usedFraction`); only presentation is inverted on the legacy branch. The widget is a `CustomStatusBarWidget` backed by a `JLabel`, and `StatusRenderer` builds the short text, HTML tooltip, and details text from the same `View` model.

The official favicon assets (`icon-16x16.png`, `icon-32x32.png`, `icon-64x64.png`) have been downloaded from `https://ollama.com/public/`. No new network requests are needed at runtime.

## Goals / Non-Goals

**Goals:**

- Render legacy plan percentages as usage (spent), consistent with ollama.com and with the existing colour threshold basis.
- Make the 5-hour session percentage visible in the hover tooltip alongside the weekly percentage.
- Prefix the status-bar value with the Ollama favicon icon for every plan and state, without the redundant word "Ollama".

**Non-Goals:**

- Changing parsing, wire-field handling, or the domain usage fraction.
- Changing which window is primary (the first of monthly/weekly/session present).
- Adding new network requests, including loading the icon remotely.
- Redesigning the plugin marketplace icon (`META-INF/pluginIcon.svg`).

## Decisions

### Flip only the legacy presentation to usage

Legacy short text uses `Format.percent(primary.used())` instead of `1 - primary.used()`. The tooltip and details present each window as `<used>% used` and drop the "remaining/left" wording; the primary summary line becomes the used percentage as well. This keeps a single polarity everywhere and matches the thresholds, which already operate on the usage fraction. Changing the parser to store a remaining fraction was rejected because it would invert the domain model and duplicate polarity logic.

### Show all legacy windows, naming the 5-hour session explicitly

The tooltip and details iterate over every parsed window and render each as `<label>: <used>% used`. The session window label is rendered as `Session (5 hours)` so the rolling 5-hour window is recognisable and matches the site's "5 hours" wording. This guarantees the 5-hour figure appears in the hover tooltip, not only in Show Details. Changing the picker order to make session primary was rejected because the request asks only to surface it in the tooltip.

### Bundle the favicon and set it on the widget label

The 16 px favicon is stored as `src/main/resources/icons/ollama.png` and the 32 px variant as `ollama@2x.png`; the widget loads it through the IntelliJ `IconLoader` and sets it on the `JLabel`. The icon is set for all plans and states (including no-key and error states) and is independent of the threshold colour, which continues to colour only the text. Keeping the icon in the platform widget rather than in `StatusRenderer.ShortText` keeps `core` free of UI resources. Using an SVG re-drawing was rejected because the requested source is the site favicon itself.

### Keep emoji only where they carry state

The cloud glyph (`☁`) and the word `Ollama` are removed from widget text; the key glyph is dropped from the no-key text, leaving `no key`. The warning glyph (`⚠`) stays as the staleness/error mark (`⚠ offline`, `⚠ bad key`, `$97.50 ⚠`). Tooltip title and details dialog still use "Ollama Balance" as the product name, where it provides context.

## Risks / Trade-offs

- [Favicon contrast on light and dark themes] → The favicon has a black outline and white fill, so it remains visible on both light and dark status bars. The 16 px and 32 px PNGs are bundled for standard and HiDPI displays.
- [Users may read old "remaining" wording in stale builds] → Tooltip, details, README, and glossary all use used percentages; the spec scenarios assert the new polarity.
- [Session label change may affect tooltip comparisons] → Tests and specs are updated together; domain glossary notes that `session` is the 5-hour window.

## Migration Plan

No data migration. Update the plugin in place; on rollback install the previous plugin zip.
