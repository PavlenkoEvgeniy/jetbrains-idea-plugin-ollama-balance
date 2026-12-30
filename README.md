# Ollama Balance

A JetBrains IDE status-bar widget that shows how many ollama.com cloud credits you have left — the Ollama favicon followed by `$97.50`.

The reading comes from ollama.com's documented `GET https://ollama.com/api/balance` endpoint, parsed defensively. The plugin does not compute or accumulate a balance of its own: whatever the endpoint reports is what you see. Ollama Balance is an unofficial plugin — it is not affiliated with, endorsed by, or supported by Ollama.

The behavioural twin of this plugin is the [VS Code extension](https://github.com/PavlenkoEvgeniy/typescript-vscode-extension-ollama-balance); this repository ports the same domain model and behaviour to the IntelliJ Platform.

## What it shows

Every state is prefixed by the ollama.com favicon icon; the status bar no longer repeats the word "Ollama".

| State | Looks like | Means |
| --- | --- | --- |
| Credits | `[Ollama icon] $97.50` | The remaining amount in dollars (included credits plus unexpired purchased ones) |
| Legacy plan | `[Ollama icon] 62% (5h 25%)` | The used percentage of the primary window, matching ollama.com, plus the 5-hour session used percentage when present (here 62% weekly used and 25% session used) |
| No key | `[Ollama icon] no key` | No API key has been stored yet |
| Degraded, with a previous value | `[Ollama icon] $97.50 ⚠` | The last successful reading, kept in place while the API is unreachable |
| Degraded, with nothing to show | `[Ollama icon] ⚠ bad key`, `offline`, `rate limited`, `HTTP 500`, `bad data` | The failure itself, because there is no stale value to fall back on |

The item is coloured from the plan's own usage: orange at ≥ 50 % used, red at ≥ 90 %. It stays uncoloured when the response carries no basis for a fraction — a plan with no allowance. Purchased credits count towards the *amount* shown but never towards the *fraction*, so buying top-ups cannot hide a plan that is nearly exhausted.

Hovering shows a tooltip with the breakdown — included and purchased credits, the plan used percentage, when the quota resets, and the spend statistics. On legacy plans the tooltip lists every usage window as a used percentage, including the 5-hour session window (`Session (5 hours)`) and the weekly window. Clicking the widget opens a menu with **Update Now**, **Set API Key…**, **Show Details**, **Ollama dashboard**, **Copy Raw Response** and **Open Settings**.

## Requirements

- IntelliJ IDEA Community or Ultimate 2023.3 or newer (other IntelliJ Platform IDEs that include `com.intellij.modules.platform` should also work)
- Java 17+ runtime (provided by the IDE)
- An ollama.com account with an API key

## Install

Every release attaches its plugin zip to the GitHub release (`ollama-balance-<version>.zip`):

1. Download the zip from the release assets.
2. In the IDE open **Settings | Plugins**, click the gear icon and choose **Install Plugin from Disk…**.
3. Pick the downloaded zip and restart the IDE.

A plugin installed from disk does not update itself; download a newer zip when you want a newer version.

## Setup

1. Create an API key at [ollama.com/settings/keys](https://ollama.com/settings/keys).
2. Click the **Ollama Balance** item in the status bar (or use **Tools | Ollama Balance**) and choose **Set API Key…**.
3. Paste the key and confirm.

The key is written to IntelliJ's `PasswordSafe`, which is backed by the operating system keychain — never to `ollama-balance.xml` or any other settings file.

## Behavior

- **Polling.** The plugin reads `balance` every `pollIntervalSeconds` seconds (default 120, range 30–1800), once at startup, and on demand. Changing the setting reschedules immediately.
- **Spend statistics.** A second, optional request to `usage` adds the spend figures shown in the tooltip and details. It is decoration, not quota: a failure there never degrades the credit reading.
- **Backoff.** Repeated failures double the wait each time, up to 8× the configured interval. A configuration change resets the backoff so the new interval takes effect at once.
- **Rate limits.** A `429` is obeyed through its `Retry-After` header (seconds or HTTP date), capped at 4 hours. ollama.com allows 10 requests per minute per account, shared across every key and device — the two endpoints appear to draw on the same budget.
- **Degradation.** A missing or rejected key means there is nothing to show; a network, HTTP or parsing failure leaves the last known value in place with a `⚠` mark and explains itself in the tooltip. A notification appears once per new kind of error, never once per poll, and always carries a **Retry now** button. Manual updates always report their outcome.
- **Formatting.** Dollars are printed with fixed two decimals and no locale formatting, so the item does not jump around between machines. Percentages are displayed as the used share, rounded to whole numbers, matching ollama.com; timestamps are printed in UTC as `22-Oct-2026 13:54 UTC`.
- **Copy raw response** puts the last raw API response bodies onto the clipboard, so a change in the API shape can be reported as a dump instead of a riddle.

## Commands

| Action | What it does |
| --- | --- |
| **Update Now** | Forces a refresh, ignoring the current backoff |
| **Set API Key…** | Stores a key in the system keychain |
| **Show Details** | Shows the quota breakdown, spend, and the time of the last update |
| **Ollama dashboard** | Opens `https://ollama.com/dashboard` in the system browser |
| **Copy Raw Response** | Copies the raw response bodies (never the key) to the clipboard |
| **Open Settings** | Opens the plugin settings |

All actions are also available from the **Tools | Ollama Balance** menu and through Search Everywhere.

## Settings

| Setting | Type | Default | Description |
| --- | --- | --- | --- |
| Poll interval (seconds) | integer, 30–1800 | `120` | How often to poll `balance` for the remaining credits and `usage` for spend statistics, in seconds. Failures back off up to 8× this interval. |

Settings are stored in `<IDE config>/options/ollama-balance.xml`. The API key is not part of that file.

## Privacy and security

- The API key is stored only in the system keychain via IntelliJ's `PasswordSafe`.
- It travels in the `Authorization` header and is never echoed into an error message, a notification, the details dialog, or the clipboard.
- The plugin talks to exactly two hosts, both on `ollama.com`: `/api/balance` and `/api/usage`. There is no telemetry and no other network traffic.
- *Copy raw response* captures response **bodies** only. They are truncated at 8 KB each, and at most the four most recent distinct URLs are kept — enough to report a shape change, not enough to accumulate.
- Nothing is sent anywhere except to ollama.com.

## Troubleshooting

| What you see | What it means | What to do |
| --- | --- | --- |
| `no key` | No key in the keychain | Run **Set API Key…** |
| `bad key` | ollama.com answered 401/403 | The key is wrong or revoked — create a new one and set it again |
| `offline` | The request never reached ollama.com | Check connectivity; the last known value stays on screen with `⚠` |
| `rate limited` | HTTP 429 | Nothing — the plugin waits out `Retry-After` on its own |
| `HTTP 500` (etc.) | Another non-OK status | Usually transient; the tooltip shows the status |
| `bad data` | The response was not JSON, or not the shape the parser expects | Run **Copy Raw Response** and attach the dump to a bug report |
| A percentage instead of dollars | Your plan is on the legacy branch, which reports windows (`monthly`, `weekly`, `session`) rather than money | Expected; the status bar shows the used percentage of the first window present, in that order, matching ollama.com |

## Development

The project uses Java 17 and the [IntelliJ Platform Gradle Plugin](https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html) 2.x. Gradle 8.10.2 or newer is required.

```sh
gradle test          # unit tests for the pure-Java core
gradle buildPlugin   # builds build/distributions/jetbrains-idea-plugin-ollama-balance-<version>.zip
```

Open the project in IntelliJ IDEA and use the **Run Plugin** configuration (or `gradle runIde`) to launch a sandbox IDE with the plugin installed.

On a machine with a slow network, the platform download can be avoided for quick feedback: `scripts/verify-local.sh` compiles sources and tests with `javac --release 17` against an already installed JetBrains IDE and runs the tests with a local JUnit jar. It expects `JBR_HOME` (or discovers a Toolbox IDE), `PLATFORM_HOME`, and `JUNIT_JAR`.

## Releasing

The release workflow (`.github/workflows/release.yml`) runs when a GitHub release is published. It checks out the release's tag, verifies that the tag matches `pluginVersion` in `gradle.properties`, runs the tests, builds the plugin zip, uploads it as a workflow artifact, and attaches it to the release.

So the order matters:

1. Bump `pluginVersion` in `gradle.properties` (and the `<version>` in `src/main/resources/META-INF/plugin.xml`) and commit it to `main`.
2. Create a GitHub release whose tag is `v<version>` — for version `X.Y.Z`, the tag is `vX.Y.Z` — pointing at that commit.
3. Publish the release. The workflow builds and attaches `ollama-balance-<version>.zip`.

A tag cannot be repointed, so if the workflow fails with a version mismatch, the fix is a new commit and a **new** tag, never a moved one. Re-running the workflow from the release page is safe: the upload uses `--clobber`.

Publishing to the JetBrains Marketplace is not part of that workflow; it is a separate manual step for a later release.

## OpenSpec

This repository is developed spec-first with [OpenSpec](https://github.com/Fission-AI/OpenSpec):

```sh
openspec list --specs
openspec list
openspec validate --strict
```

The current change lives in `openspec/changes/add-ollama-balance-plugin/`; archived specs are kept in `openspec/specs/`.

## License

MIT — see [LICENSE](LICENSE).

## Further reading

- [GLOSSARY.md](GLOSSARY.md) — the domain glossary: what *credits*, *window*, *period* and *usage fraction* mean here, and which of them are wire concepts rather than domain ones.
- [docs/adr](docs/adr) — the decisions behind the current shape:
  - [0001](docs/adr/0001-java-and-intellij-platform.md) — Java 17 and the IntelliJ Platform Gradle Plugin
