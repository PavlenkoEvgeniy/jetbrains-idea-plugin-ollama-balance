# Ollama Balance — Glossary

A JetBrains IDE plugin that shows in the status bar how much ollama.com cloud quota the account has left. The single source of truth is the account's `GET /api/balance` endpoint; the plugin does not compute or accumulate a balance of its own. The domain terms match those of the VS Code extension `typescript-vscode-extension-ollama-balance`.

## Language

### Displayed value

**Remaining**:
The part of the quota not yet spent by the account. Shown in dollars when the API provides them. On legacy plans the API reports the remaining share (`remaining_percent`), but the plugin displays the used share (`1 − remaining`) to match ollama.com.

**Credits**:
Money that measures quota on new-plan accounts. Split into included and purchased.
_Avoid_: balance (as a field name), "балланс"

**Included**:
Credits included in the plan; refreshed on the plan's reset schedule.

**Purchased**:
Credits bought on top of the plan; only unexpired ones count.

**Period**:
The interval for which included credits are granted, with `from`/`until` bounds. New plans have one; legacy plans have usage windows instead.
_Avoid_: window (for a new-plan period)

**Reset**:
The moment the quota is refreshed: the end of the period on new plans, a window's `resets_at` on legacy plans.

### Usage

**Usage fraction**:
The domain quantity: the spent share of the quota, a number from 0 to 1. Remaining = 1 − fraction. It is the unit for all thresholds and colours, and the value displayed as a percentage on legacy plans.
This is a domain concept, not a wire field. There are several wire representations, and they disagree both in unit and in polarity: `usage` is spent, a fraction 0..1; `remaining_percent` is left, percent 0..100. They are converted to the domain quantity exactly once, at the parsing boundary; raw wire values never travel further.
_Avoid_: calling `usage` or `remaining_percent` a "usage fraction" without saying it is a wire value

**Usage window**:
The interval to which quota applies on legacy plans: monthly, weekly, or session. New plans have no windows — only a period.
_Avoid_: period (for legacy windows), limit

**Session window**:
The rolling 5-hour usage window on legacy plans (wire name `session`), displayed as `Session (5 hours)`.

**Spend**:
The amount spent over a time range. Statistics, not quota: it comes from `GET /api/usage` (`totals.usage_usd`) and does not count towards the remaining balance.
_Avoid_: spend window, activity, cost

### Account

**Plan**:
The account's ollama.com tariff (`pro`, `max`, `team`, `free`). It determines the included credit amount, but the plugin does not compute it — it comes from the API response.
_Avoid_: subscription

**API key**:
A personal ollama.com key the plugin uses to query the API. Stored in IntelliJ Platform's `PasswordSafe`, not in `ollama-balance.xml`.
_Avoid_: token, session

### States

**Degraded state**:
No key set / request failed / response did not parse. The error is explained in the tooltip, while the last known value stays in the status bar with a staleness mark — except when there is no data at all (no key or the key was rejected). A notification is shown only once per state change.

**Threshold**:
A usage-fraction boundary at which the item changes colour: orange at ≥ 50 %, red at ≥ 90 %.

## External dependencies

ollama.com domain: `GET /api/balance` is the documented source of quota (included and purchased credits); `GET /api/usage` is documented spend statistics and returns no quota. Both `balance` and `usage` allow 10 requests per minute per user, and the limit is shared across all keys and devices. Whether it is shared between the two endpoints is not stated in the documentation.
