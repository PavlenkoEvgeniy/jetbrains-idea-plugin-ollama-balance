# Tasks

## 1. Settings hint wrapping

- [x] 1.1 Replace the HTML `JLabel` hint in `OllamaBalanceConfigurable` with a non-editable wrapping `JTextArea` styled with the label font and foreground, placed in `BorderLayout.CENTER`
- [x] 1.2 Verify the plugin sources compile against the local IntelliJ Platform and run the unit test suite via `scripts/verify-local.sh`

## 2. Verification

- [x] 2.1 Validate the OpenSpec change with `openspec validate --strict wrap-settings-hint` and archive it after syncing the `quota-polling` spec

## Workflow follow-up

- Commit, push the fix branch, merge into `main`, bump the version, and publish the release.
