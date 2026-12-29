# Tasks

## 1. Legacy percentage presentation

- [x] 1.1 Change legacy short text in `StatusRenderer` to render the primary window's used fraction (`Format.percent(primary.used())`), and verify `StatusRendererTest` expects `60%` for `weekly.remaining_percent = 40`
- [x] 1.2 Render every legacy window in tooltip and details as a used percentage, label the session window `Session (5 hours)`, and verify tests assert the 5-hour session percentage appears in both tooltip and details
- [x] 1.3 Update `StatusRendererTest` expectations for changed legacy short text, tooltip, and details, and verify all core tests pass

## 2. Favicon icon and status-bar text

- [x] 2.1 Add the ollama.com favicon assets (`icons/ollama.png` 16x16, `icons/ollama@2x.png` 32x32) from the downloaded site images and verify both files are valid PNGs in `src/main/resources/icons/`
- [x] 2.2 Set the favicon icon on the status-bar widget's `JLabel` for every view state and remove "Ollama" and the cloud/key glyphs from `StatusRenderer` short texts (`$97.50`, `60%`, `no key`, `⚠ offline`, stale `⚠`), and verify the widget compiles against the IntelliJ Platform and `StatusRendererTest` covers the texts
- [x] 2.3 Verify legacy no-primary, stale, no-key, and error states render with the icon and without the word "Ollama" in their short text via tests

## 3. Documentation and verification

- [x] 3.1 Update `README.md` state table, tooltip description, and troubleshooting for used percentages, the 5-hour session window, and icon-prefixed texts; verify the documented examples match `StatusRendererTest`
- [x] 3.2 Update `GLOSSARY.md` to note the legacy displayed value is the used share and that `session` is the 5-hour window; verify terms match the tooltip and README
- [x] 3.3 Run the full unit test suite via `scripts/verify-local.sh` and `openspec validate --strict update-status-bar-display`; verify all tests and validation pass

## Workflow follow-up

- Archive the OpenSpec change after implementation and verification.
- Verify the archive updated `openspec/specs/quota-indicator/spec.md` and `openspec/specs/api-key-management/spec.md`.
