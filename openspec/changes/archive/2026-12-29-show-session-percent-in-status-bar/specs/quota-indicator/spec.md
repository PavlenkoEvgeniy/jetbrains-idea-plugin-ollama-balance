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

## ADDED Requirements

### Requirement: Legacy session percentage in the status bar

When a legacy response contains a session window alongside another primary window, the status-bar widget SHALL show both used percentages: the primary window first, then `(5h <session percent>)`. When the session window is the primary window or is absent, the widget SHALL show only the primary percentage.

#### Scenario: Weekly and session windows are both shown
- **WHEN** the API returned `weekly.remaining_percent = 40` and `session.remaining_percent = 25`
- **THEN** the widget shows the Ollama icon followed by `60% (5h 75%)`

#### Scenario: Session-only response is not duplicated
- **WHEN** the API returned only `session.remaining_percent = 75`
- **THEN** the widget shows the Ollama icon followed by `25%`
