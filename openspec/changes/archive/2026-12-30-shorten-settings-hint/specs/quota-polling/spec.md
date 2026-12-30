# Spec Delta

## MODIFIED Requirements

### Requirement: Settings hint wraps within the panel

The plugin settings screen SHALL display the poll-interval explanation as `Time interval for balance update.` and SHALL NOT require horizontal scrolling.

#### Scenario: Explanation fits a narrow settings panel
- **WHEN** the plugin settings screen is shown
- **THEN** the explanation reads `Time interval for balance update.` and no horizontal scrollbar is shown
