# Spec Delta

## MODIFIED Requirements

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
