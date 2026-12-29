# api-key-management Specification

## Purpose

Stores the ollama.com API key in the IDE's system password storage, prompts for it safely, and prevents the key from leaking into diagnostics or the clipboard.

## Requirements

### Requirement: Secure API key storage

The plugin SHALL store the API key only in IntelliJ Platform's `PasswordSafe` (system password storage) and SHALL NOT write it to XML settings files, logs, or its own files on disk.

#### Scenario: Saving the key
- **WHEN** the user enters a non-empty key in the "Set API Key…" action
- **THEN** the key is stored through `PasswordSafe` and never appears in plugin configuration files

#### Scenario: Reading the key for polling
- **WHEN** the plugin performs a poll
- **THEN** the key is read from `PasswordSafe` and passed only in the `Authorization` header

### Requirement: API key entry

The "Set API Key…" action SHALL prompt for the key as a password. After saving a non-empty key the plugin SHALL immediately start a refresh. Cancelling or submitting an empty value SHALL NOT change the stored key.

#### Scenario: Successful key entry
- **WHEN** the user enters a key and confirms the dialog
- **THEN** the plugin stores the key, shows a notification that it was saved, and starts "Update Now"

#### Scenario: Cancelling key entry
- **WHEN** the user closes the key dialog without confirming
- **THEN** the previously stored key stays unchanged

#### Scenario: Empty key
- **WHEN** the user confirms the dialog with an empty field
- **THEN** the key is not stored and no poll starts

### Requirement: No-key state

If no API key is stored, the plugin SHALL NOT make network requests and SHALL show the "no key" state explaining where to create a key and which action stores it.

#### Scenario: Startup without a key
- **WHEN** the plugin starts and `PasswordSafe` has no key
- **THEN** the widget shows the Ollama icon followed by `no key` and no network requests are sent

#### Scenario: Tooltip without a key
- **WHEN** the user hovers over the widget in the "no key" state
- **THEN** the tooltip explains that no key is set and references `https://ollama.com/settings/keys` and "Set API Key…"

### Requirement: Key leak protection

The API key SHALL NOT appear in error messages, notifications, logs, the widget tooltip, the details dialog, or the clipboard. Raw responses for diagnostics SHALL contain HTTP response bodies only.

#### Scenario: Auth error contains no key
- **WHEN** the API answered 401 or 403
- **THEN** the error message and the stored raw response do not contain the key value

#### Scenario: Copying raw responses
- **WHEN** the user selects "Copy Raw Response"
- **THEN** the clipboard receives URLs, HTTP statuses, receive times, and response bodies without the `Authorization` header or the key

### Requirement: Bounded raw response buffer

The plugin SHALL keep in memory at most the four most recent responses for distinct URLs, truncating each response body to 8 KB. With no captured responses, "Copy Raw Response" SHALL report that there is nothing yet.

#### Scenario: Body longer than the limit
- **WHEN** the API returns a body longer than 8 KB
- **THEN** the buffer keeps only the first 8 KB with a truncation marker

#### Scenario: Copying with no captured responses
- **WHEN** the user selects "Copy Raw Response" before any HTTP response
- **THEN** the plugin shows a notification that there is no data yet and does not clear the clipboard
