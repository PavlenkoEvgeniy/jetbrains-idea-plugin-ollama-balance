# quota-indicator Specification

## Purpose

Shows the remaining ollama.com cloud quota in the JetBrains IDE status bar and provides access to details, actions, and clear error states.

## Requirements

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

### Requirement: Legacy session percentage in the status bar

When a legacy response contains a session window alongside another primary window, the status-bar widget SHALL show both used percentages: the primary window first, then `(5h <session percent>)`. When the session window is the primary window or is absent, the widget SHALL show only the primary percentage.

#### Scenario: Weekly and session windows are both shown
- **WHEN** the API returned `weekly.remaining_percent = 40` and `session.remaining_percent = 25`
- **THEN** the widget shows the Ollama icon followed by `60% (5h 75%)`

#### Scenario: Session-only response is not duplicated
- **WHEN** the API returned only `session.remaining_percent = 75`
- **THEN** the widget shows the Ollama icon followed by `25%`

### Requirement: Colour thresholds by usage fraction

The widget SHALL colour the value orange at a usage fraction ≥ 50 % and red at ≥ 90 %. When the response has no basis for a fraction (no allowance or no legacy window), the widget SHALL stay uncoloured.

#### Scenario: The 50 % threshold turns orange
- **WHEN** the usage fraction is 0.5
- **THEN** the widget is coloured orange

#### Scenario: The 90 % threshold turns red
- **WHEN** the usage fraction is 0.9
- **THEN** the widget is coloured red

#### Scenario: Purchased credits do not hide plan usage
- **WHEN** the included balance is 10 % of the allowance and purchased credits are large
- **THEN** the usage fraction is computed from included credits only and the widget is coloured red

#### Scenario: No basis for colour
- **WHEN** the allowance is absent or zero
- **THEN** the widget receives neither a warning nor a red colour

### Requirement: Tooltip breakdown

On hover the widget SHALL show a tooltip with the quota breakdown: remaining amount, included and purchased credits, plan usage percentage, reset moment, spend statistics, and the time of the last successful update. For legacy plans the tooltip SHALL show every usage window — including the 5-hour session window — as a used percentage. The tooltip SHALL NOT include a footer hint listing click actions.

#### Scenario: Money branch in the tooltip
- **WHEN** the last successful response contains the money branch
- **THEN** the tooltip shows the remaining amount, included credits with the allowance, purchased credits when present, plan usage percentage, and reset moment

#### Scenario: Legacy branch in the tooltip
- **WHEN** the last successful response contains legacy windows with `session.remaining_percent = 75` and `weekly.remaining_percent = 40`
- **THEN** the tooltip shows `Session (5 hours): 25% used`, `Weekly: 60% used`, and the weekly reset time

#### Scenario: Spend statistics are optional
- **WHEN** the `/api/usage` request failed but `/api/balance` succeeded
- **THEN** the tooltip shows the quota without a spend line and does not enter the error state

#### Scenario: Tooltip has no click-action footer
- **WHEN** the user hovers over the widget in any state
- **THEN** the tooltip contains no footer hint about clicking the widget

### Requirement: Plugin actions

The plugin SHALL provide the actions "Update Now", "Set API Key…", "Show Details", "Ollama dashboard", "Copy Raw Response", and "Open Settings". Clicking the widget SHALL open a menu with these actions, "Show Details" SHALL show a dialog with the quota breakdown, spend, and update time, and "Ollama dashboard" SHALL open `https://ollama.com/dashboard` in the browser.

#### Scenario: Clicking the widget opens the action menu
- **WHEN** the user clicks the status-bar widget
- **THEN** a menu opens with "Update Now", "Set API Key…", "Show Details", "Ollama dashboard", "Copy Raw Response", and "Open Settings"

#### Scenario: Showing details without data
- **WHEN** the user selects "Show Details" and no successful response has arrived yet
- **THEN** the dialog says there is no data and suggests refreshing after setting the key

#### Scenario: Opening the Ollama dashboard
- **WHEN** the user selects "Ollama dashboard"
- **THEN** `https://ollama.com/dashboard` opens in the system browser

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

### Requirement: Value formatting

The plugin SHALL format dollars with two fixed decimals without locale, percentages as whole numbers, and timestamps in UTC as `dd-MMM-yyyy HH:mm UTC` with English month abbreviations.

#### Scenario: Fixed money format
- **WHEN** the remaining amount is 1234.5 dollars
- **THEN** it is displayed as `$1234.50`

#### Scenario: Timestamp in UTC
- **WHEN** the reset moment is `2026-10-22T13:54:37Z`
- **THEN** it is displayed as `22-Oct-2026 13:54 UTC`
