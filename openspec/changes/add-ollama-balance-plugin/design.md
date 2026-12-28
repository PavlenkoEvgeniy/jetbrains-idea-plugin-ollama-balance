# Design

## Context

See `proposal.md`: this change ports the behaviour of the VS Code extension `typescript-vscode-extension-ollama-balance` to a JetBrains plugin. The domain model comes from its `CONTEXT.md`: remaining, credits, usage fraction, window, period, spend; wire values are converted to the usage fraction once at the parsing boundary. The development environment can have a slow network, so the project must build with the standard Gradle plugin in CI while still allowing a local compilation check without downloading the IntelliJ Platform.

## Goals / Non-Goals

**Goals:**

- Reproduce the observable behaviour of the VS Code extension in JetBrains IDEs: widget, formatting, details, backoff, `Retry-After`, secure key storage, and raw-response diagnostics.
- Keep domain logic (parsing, formatting, states, polling policy) in pure Java classes with no IntelliJ Platform dependency, covered by fast unit tests.
- Produce a reproducible plugin zip build and a GitHub release.

**Non-Goals:**

- Publishing to the JetBrains Marketplace (requires separate registration and manual steps; the GitHub release artifact is enough for the first version).
- Supporting IDEs outside the IntelliJ Platform; no product-specific dependencies are added.
- Migrating the key from VS Code or from a deprecated setting: the new plugin has no legacy user settings.

## Decisions

### Java 17 and IntelliJ Platform Gradle Plugin 2.x

The plugin is written in Java 17, not Kotlin. This avoids the Kotlin compiler and related dependencies, keeps the domain code compact and testable with plain JUnit, and still exposes the full IntelliJ Platform API. The build uses `org.jetbrains.intellij.platform` 2.x with `intellijIdeaCommunity("2024.3.5")`, `sinceBuild = "233"`, and no upper bound (`untilBuild` is not set), so the plugin installs on IDEA 2024.3 and newer. The alternative — Kotlin with the older `org.jetbrains.intellij` 1.x — was rejected as heavier and outdated.

When Gradle cannot download the platform on a slow network, `scripts/verify-local.sh` still compiles with `javac --release 17` against a locally installed IntelliJ Platform and runs the unit tests; CI uses the standard `gradle test` and `gradle buildPlugin` tasks.

### Split into `core` and the platform layer

The `dev.pavlenkoevgeniy.ollamabalance.core` package contains pure Java classes:

- `Json` — minimal defensive JSON parser and field readers;
- `HttpLayer`, `HttpTransport`, `RequestError`, `RawResponse` — HTTP boundary and error classification;
- `Quota`, `QuotaParser`, `QuotaWindow`, `WindowName` — money and percentage branches of `/api/balance`;
- `Spend`, `SpendParser` — `/api/usage` parsing;
- `Format` — money, percentages, and UTC moments;
- `StatusRenderer`, `View`, `Snapshot` — widget text, HTML tooltip, and details text;
- `PollingPolicy` — intervals, backoff, and `Retry-After`.

The `dev.pavlenkoevgeniy.ollamabalance` package contains `OllamaBalanceService`, `OllamaBalanceStatusBarWidget`, `OllamaBalanceStatusBarWidgetFactory`, actions, settings, and notifications. This split lets domain tests run without starting an IDE. The alternative — a single package tested through platform fixtures — was rejected as heavy and slow.

### Widget via `CustomStatusBarWidget`

The widget is a `CustomStatusBarWidget` backed by a `JLabel`: it supports text colour thresholds at 50 %/90 %, an HTML tooltip, and click handling. The alternative `StatusBarWidget.TextPresentation` cannot change text colour, and a separate tool window is overkill for one value. The widget stores the `StatusBar` reference from `install` and updates with `statusBar.updateWidget(ID)` on the EDT.

### HTTP and JSON without external libraries

The HTTP layer uses `java.net.http.HttpClient` with connect and request timeouts, and JSON uses a recursive parser. This removes runtime dependencies and avoids conflicts with IDE libraries. `HttpTransport` is a functional interface, so HTTP error and `Retry-After` tests need no real network. The `Authorization` header is built only at request time and never reaches `RawResponse` or exception messages.

### State, threads, and scheduling

`OllamaBalanceService` is an application service. Network calls run on the application thread pool, while state and UI updates happen via `invokeLater` on the EDT. A refresh requested while a poll is in flight does not start a parallel poll: it sets a deferred manual-refresh flag. Scheduling uses `AppExecutorUtil.getAppScheduledExecutorService()`. Delay policy lives in `PollingPolicy` and is tested: base interval 30–1800 seconds (default 120), backoff ×2 up to ×8, `Retry-After` at least the requested wait and at most 4 hours.

### API key and settings

The key is stored in `PasswordSafe` with `CredentialAttributes("OllamaBalance", "apiKey")`. Entry uses the standard `Messages.showPasswordDialog`; a successful save immediately triggers a refresh. The `pollIntervalSeconds` setting lives in a `PersistentStateComponent` (`OllamaBalanceSettings`, file `ollama-balance.xml`) and is edited in a `Configurable`; the key never enters that XML.

### Notifications and degradation

Errors are classified as `auth`, `network`, `rateLimit`, `http`, `parse`. On `auth`, the last value is not shown; on other errors the last snapshot stays with a `⚠` mark. A notification for a new error kind is created through `notificationGroup` once per kind and carries a "Retry now" action; manual refresh always reports its result. Raw response bodies are capped at 8 KB and the four most recent URLs; "Copy Raw Response" copies them through `CopyPasteManager`.

### Build and release

The plugin version lives in `gradle.properties` (`pluginVersion`); `build.gradle.kts` passes it to `pluginConfiguration.version`. `.github/workflows/release.yml` runs on `release: published`, checks the `v<version>` tag against `pluginVersion`, runs `gradle test buildPlugin`, renames the zip to `ollama-balance-<version>.zip`, and attaches it to the release with `gh release upload --clobber`. The alternative — building only locally — was rejected because the artifact must be reproducible from the tag.

## Risks / Trade-offs

- [Response shape changes in `/api/balance`] → defensive parser with diagnostics naming the keys actually seen, a raw-response buffer, and "Copy Raw Response".
- [Shared 10 requests/minute account limit] → default 120 second interval, `Retry-After`, backoff; `/api/usage` is optional and never breaks quota.
- [Slow network for local builds] → Gradle build runs in CI, while local verification uses `javac` against already installed IDE jars.
- [API compatibility across IDE versions] → stable public APIs, compilation against 2024.3.5, `sinceBuild = "233"`, open upper bound.
- [Platform password storage unavailable in some environments] → `PasswordSafe` degrades gracefully; storage errors are reported to the user and the key is never duplicated into settings.
- [Colour thresholds depend on theme] → `JBColor` light/dark pairs keep orange and red readable.

## Migration Plan

The project starts from scratch in the public repository `jetbrains-idea-plugin-ollama-balance`; no data migration is needed. The first release is `v1.0.0` with the zip artifact attached. Rollback is installing the previous plugin zip from GitHub Releases and restarting the IDE.
