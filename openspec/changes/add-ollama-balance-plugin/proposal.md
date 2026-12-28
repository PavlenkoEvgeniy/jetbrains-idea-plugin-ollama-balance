# Proposal

## Why

JetBrains IDEA users cannot see their remaining ollama.com cloud credits directly in the IDE, even though a VS Code extension already does this. A separate plugin is needed with the same behaviour and the same domain model on the IntelliJ Platform: a status-bar widget, secure API key storage, and periodic polling of the documented `GET /api/balance` endpoint.

## What Changes

- Create a Java plugin for the IntelliJ Platform (IntelliJ IDEA Community/Ultimate and compatible IDEs) with an `Ollama Balance` status-bar widget.
- The widget shows remaining credits in dollars, and on legacy plans the remaining percentage of a window; when the API is unreachable it keeps the last value with a staleness mark.
- The API key is stored in IntelliJ's system password storage (`PasswordSafe`), never in settings files; add a "Set API Key…" action.
- The plugin periodically polls `GET https://ollama.com/api/balance` and fetches `GET https://ollama.com/api/usage` as optional spend statistics.
- Implement failure backoff, `Retry-After` handling for `429`, a configurable poll interval, and the actions "Update Now", "Show Details", "Copy Raw Response", and "Open Settings".
- Add defensive parsing for both `/api/balance` branches, unit tests, plugin packaging, a release workflow, and a public GitHub repository with installation and development docs.

## Capabilities

### New Capabilities

- `quota-indicator`: status-bar quota rendering, tooltip breakdown, colour thresholds, degraded state, and plugin actions.
- `quota-polling`: background polling of `/api/balance` and `/api/usage`, interval, backoff, `429` handling, and manual refresh.
- `api-key-management`: secure API key storage, key entry, no-key state, and protection against key leaks into diagnostics.

### Modified Capabilities

None.

## Impact

- New repository `jetbrains-idea-plugin-ollama-balance` with Java 17 sources and an IntelliJ Platform Gradle Plugin build.
- External dependencies: IntelliJ Platform API and JUnit for tests; no new runtime libraries beyond the JDK and the platform.
- Network calls only to `ollama.com` (`/api/balance` and `/api/usage`).
- Public GitHub release with the installable plugin artifact.
