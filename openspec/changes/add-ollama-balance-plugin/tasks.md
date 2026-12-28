# Tasks

## 1. Repository and build scaffold

- [x] 1.1 Create the Java plugin structure (`src/main/java`, `src/main/resources/META-INF`, `src/test/java`), `.gitignore`, and `LICENSE`, and verify the files exist in the project tree
- [x] 1.2 Add `settings.gradle.kts`, `build.gradle.kts` with the IntelliJ Platform Gradle Plugin 2.x, `gradle.properties` with `pluginVersion=1.0.0`, Java 17, and JUnit; verify the version is consistent across the build
- [x] 1.3 Add `plugin.xml`, the `META-INF/pluginIcon.svg` icon, and the resource bundle; verify that every class referenced by the XML exists
- [x] 1.4 Add `docs/adr/0001-java-and-intellij-platform.md` and `README.md` with install, development, and release instructions; verify the documented commands match the real paths and tasks

## 2. Domain core: JSON, HTTP, quota, spend, formatting

- [x] 2.1 Implement `core.Json` with a defensive JSON parser and field-reading helpers; verify with tests for nested objects, arrays, escapes, numbers, and diagnostic messages
- [x] 2.2 Implement `core.HttpLayer`, `HttpTransport`, `RequestError`, `RawResponse` with `auth`/`network`/`rateLimit`/`http`/`parse` classification, `Retry-After` parsing, an 8 KB body limit, and no key in errors; verify with unit tests on a fake transport
- [x] 2.3 Implement `core.Quota`, `QuotaParser`, credits/percent branches, `usedFraction`, `remainingUsd`, and `primaryWindow`; verify with tests for all scenarios in `specs/quota-indicator` and `specs/api-key-management`, including string numbers and defensive errors
- [x] 2.4 Implement `core.Spend` and `SpendParser`; verify with tests for `totals.usage_usd`, `range`, dates, and missing-field diagnostics
- [x] 2.5 Implement `core.Format` (money, percentages, UTC moment, window labels); verify with tests for the fixed format and month/year boundaries

## 3. Presentation and polling policy

- [x] 3.1 Implement `core.View`, `Snapshot`, `StatusRenderer`: texts for every state, HTML tooltip, details text, short errors, and colour thresholds; verify with tests for display, degradation, and tooltip scenarios
- [x] 3.2 Implement `core.PollingPolicy`: interval clamp 30–1800, backoff ×2 up to ×8, `Retry-After` in seconds and HTTP date, 4-hour cap, and reset on success/settings change; verify with tests for all `specs/quota-polling` scenarios

## 4. IntelliJ Platform integration

- [x] 4.1 Implement `OllamaBalanceSettings` as a `PersistentStateComponent` with the poll interval and `OllamaBalanceConfigurable` with an input field; verify compilation against the IntelliJ Platform API and that the settings state contains no key
- [x] 4.2 Implement key storage via `PasswordSafe`/`CredentialAttributes` and the "Set API Key…" dialog; verify that empty input and cancel do not change the key, while saving triggers a refresh
- [x] 4.3 Implement `OllamaBalanceService`: polling `/api/balance` and `/api/usage`, scheduling, deferred manual refresh without parallel polls, one notification per new error kind, raw-response buffer, and clipboard copy via `CopyPasteManager`
- [x] 4.4 Implement `OllamaBalanceStatusBarWidget` and its factory via `CustomStatusBarWidget` with threshold colouring, HTML tooltip, and action popup; verify compilation and `plugin.xml` registration
- [x] 4.5 Implement the `UpdateNow`, `SetApiKey`, `ShowDetails`, `CopyRawResponse`, and `OpenSettings` actions plus the popup group; verify that every ID from `plugin.xml` resolves and the actions match `specs/quota-indicator` and `specs/api-key-management`
- [x] 4.6 Compile all sources and tests and run the unit tests locally against an installed IntelliJ Platform; confirm all 63 tests pass (CI runs the same suite again)

## 5. Documentation, CI, and release

- [x] 5.1 Fill in `GLOSSARY.md` with the domain terms and link to the source VS Code extension; verify the terms match tooltip and README wording
- [x] 5.2 Add `.github/workflows/release.yml` and `.github/workflows/ci.yml`: tag check, tests, `buildPlugin`, attaching the zip to the release; verify YAML syntax and consistency with `pluginVersion`
- [ ] 5.3 Run `openspec validate --strict add-ollama-balance-plugin`, confirm CI tests and the plugin build pass in GitHub Actions, and record the result
- [ ] 5.4 Create the public GitHub repository, commit and push, merge the change, and publish the `v1.0.0` release with the zip artifact; verify the release and artifact via `gh`

## Workflow follow-up

- Archive the OpenSpec change after the specifications and release are verified.
- Verify that the archive updated the main specs under `openspec/specs/`.
