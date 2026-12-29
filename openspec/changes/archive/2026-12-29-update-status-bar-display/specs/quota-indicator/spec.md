# Spec Delta

## MODIFIED Requirements

### Requirement: Status-bar widget with remaining quota

The plugin SHALL register an `Ollama Balance` widget in the status bar. For the money branch it SHALL show `$<amount>`, for the legacy branch `<used percent>` (the used share of the primary window, matching ollama.com), and with no key `no key`. In every state the widget SHALL show the ollama.com favicon icon and SHALL NOT include the word "Ollama" in its text.

#### Scenario: Money branch shows remaining dollars
- **WHEN** the API returned `included.balance_usd = 72.5` and `purchased.balance_usd = 25`
- **THEN** the widget shows the Ollama icon followed by `$97.50`

#### Scenario: Legacy branch shows remaining window percentage
- **WHEN** the API returned the legacy branch with `weekly.remaining_percent = 40`
- **THEN** the widget shows the Ollama icon followed by `60%`

#### Scenario: No API key is set
- **WHEN** the plugin has no stored API key
- **THEN** the widget shows the Ollama icon followed by `no key`

### Requirement: Tooltip breakdown

On hover the widget SHALL show a tooltip with the quota breakdown: remaining amount, included and purchased credits, plan usage percentage, reset moment, spend statistics, and the time of the last successful update. For legacy plans the tooltip SHALL show every usage window — including the 5-hour session window — as a used percentage.

#### Scenario: Money branch in the tooltip
- **WHEN** the last successful response contains the money branch
- **THEN** the tooltip shows the remaining amount, included credits with the allowance, purchased credits when present, plan usage percentage, and reset moment

#### Scenario: Legacy branch in the tooltip
- **WHEN** the last successful response contains legacy windows with `session.remaining_percent = 75` and `weekly.remaining_percent = 40`
- **THEN** the tooltip shows `Session (5 hours): 25% used`, `Weekly: 60% used`, and the weekly reset time

#### Scenario: Spend statistics are optional
- **WHEN** the `/api/usage` request failed but `/api/balance` succeeded
- **THEN** the tooltip shows the quota without a spend line and does not enter the error state

### Requirement: Degraded state and notifications

On network, HTTP, or parsing errors the plugin SHALL keep the last successful value with a `⚠` mark. With no data or a rejected key it SHALL show a short reason. A notification SHALL appear once per new error kind, and manual refresh SHALL always report the result.

#### Scenario: Network error keeps the last value
- **WHEN** the last poll failed with a network error and a previous value was successful
- **THEN** the widget shows the previous value with `⚠` and the tooltip explains the error

#### Scenario: Error with no previous data
- **WHEN** the first poll failed with a network error
- **THEN** the widget shows the Ollama icon followed by `⚠ offline`

#### Scenario: Rejected key does not show stale data
- **WHEN** the API answered 401 or 403
- **THEN** the widget shows the Ollama icon followed by `⚠ bad key` without a stale value

#### Scenario: Repeated errors of the same kind do not spam notifications
- **WHEN** several consecutive polls fail with the same error kind
- **THEN** the notification is shown only once, while manual refresh always reports its result
