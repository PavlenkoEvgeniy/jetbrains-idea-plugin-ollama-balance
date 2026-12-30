# quota-polling Specification

## Purpose

Provides timely and gentle polling of the ollama.com API: periodic remaining-quota updates, correct error handling, and respect for rate limits.

## Requirements

### Requirement: Periodic quota polling

The plugin SHALL request `GET https://ollama.com/api/balance` once at startup and then at a configurable interval. The interval SHALL default to 120 seconds and SHALL be clamped to the 30–1800 second range.

#### Scenario: First poll at startup
- **WHEN** the plugin starts and an API key is stored
- **THEN** the plugin requests `/api/balance` without waiting for the first interval

#### Scenario: Interval outside the range
- **WHEN** the stored setting is less than 30 or greater than 1800
- **THEN** the plugin uses the nearest valid bound, 30 or 1800 seconds

#### Scenario: Polling on schedule
- **WHEN** the previous successful poll finished and the interval is 120 seconds
- **THEN** the next request runs approximately 120 seconds later

### Requirement: Optional spend statistics

After a successful quota request the plugin SHALL request `GET https://ollama.com/api/usage` for spend statistics. A failure of this request SHALL NOT move the widget into the error state and SHALL NOT discard the successful remaining balance.

#### Scenario: Spend request succeeds
- **WHEN** both requests succeed
- **THEN** the plugin stores the remaining balance and spend statistics in one snapshot

#### Scenario: Spend request fails
- **WHEN** `/api/balance` succeeds but `/api/usage` returns an error or invalid JSON
- **THEN** the widget stays successful with the balance but without spend statistics

### Requirement: Backoff on repeated errors

On each quota poll failure the plugin SHALL double the delay until the next poll, starting from the base interval and never exceeding eight times that interval. A successful poll SHALL reset the backoff multiplier to one.

#### Scenario: Delay grows on errors
- **WHEN** three consecutive polls fail with a network error at a 120 second interval
- **THEN** the delays after them are 240, 480, and 960 seconds

#### Scenario: Backoff ceiling
- **WHEN** errors continue at a 120 second interval
- **THEN** the delay never exceeds 960 seconds (8 × 120)

#### Scenario: Success resets backoff
- **WHEN** a poll succeeds after several failures
- **THEN** the next delay equals the base interval

### Requirement: Respect Retry-After

On a `429` response the plugin SHALL read the `Retry-After` header as seconds or an HTTP date and SHALL wait at least the requested time. The wait SHALL be capped at four hours. An invalid or missing header SHALL be ignored.

#### Scenario: Retry-After in seconds
- **WHEN** the API answers `429` with `Retry-After: 30`
- **THEN** the next request runs no earlier than 30 seconds later if the base backoff is smaller

#### Scenario: Retry-After as an HTTP date
- **WHEN** the API answers `429` with a date 45 seconds in the future
- **THEN** the plugin computes a 45 second delay from the current moment

#### Scenario: Excessive Retry-After is capped
- **WHEN** the API requests a 10 hour wait
- **THEN** the plugin waits no more than 4 hours

### Requirement: Manual refresh and settings changes

The "Update Now" action SHALL start a poll immediately, ignoring the current backoff. Changing the interval in settings SHALL reset the backoff and reschedule the next poll using the new interval.

#### Scenario: Manual refresh during backoff
- **WHEN** the plugin is waiting after an error and the user selects "Update Now"
- **THEN** the request runs immediately rather than after the delay ends

#### Scenario: Changing the interval
- **WHEN** the user changes the interval in settings and applies the changes
- **THEN** backoff is reset and the next poll is scheduled with the new interval

### Requirement: Settings hint wraps within the panel

The plugin settings screen SHALL display the poll-interval explanation as `Time interval for balance update.` and SHALL NOT require horizontal scrolling.

#### Scenario: Explanation fits a narrow settings panel
- **WHEN** the plugin settings screen is shown
- **THEN** the explanation reads `Time interval for balance update.` and no horizontal scrollbar is shown

### Requirement: Settings spinner keeps its natural width

The plugin settings screen SHALL show the poll-interval spinner at its preferred width beside the "Poll interval (seconds):" label, not stretched across the panel.

#### Scenario: Spinner is not stretched
- **WHEN** the plugin settings screen is shown
- **THEN** the poll-interval spinner keeps its preferred width and sits next to the "Poll interval (seconds):" label

### Requirement: Network address restrictions

The plugin SHALL make network requests only to `https://ollama.com/api/balance` and `https://ollama.com/api/usage` and SHALL NOT send telemetry or data anywhere else.

#### Scenario: Outgoing request list
- **WHEN** the plugin performs a normal poll
- **THEN** the only HTTP requests go to the two allowed ollama.com endpoints
