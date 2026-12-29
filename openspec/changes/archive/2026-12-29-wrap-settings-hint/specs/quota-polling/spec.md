# Spec Delta

## ADDED Requirements

### Requirement: Settings hint wraps within the panel

The plugin settings screen SHALL display the poll-interval explanation wrapped to the available panel width and SHALL NOT require horizontal scrolling.

#### Scenario: Explanation fits a narrow settings panel
- **WHEN** the plugin settings screen is narrower than the explanation's unwrapped line
- **THEN** the explanation wraps onto multiple lines and no horizontal scrollbar is shown
