# Tasks

## 1. Settings spinner layout

- [x] 1.1 Replace the `BorderLayout` settings row with a left-aligned `FlowLayout` so the spinner stays at its preferred width next to the label, and verify compilation

## 2. Tooltip and dashboard action

- [x] 2.1 Remove the click-action footer from `StatusRenderer.tooltipHtml` and update `StatusRendererTest` to assert the footer is absent for every state; verify tests pass
- [x] 2.2 Add `OpenDashboardAction` opening `https://ollama.com/dashboard` via `BrowserUtil.browse`, register it as "Ollama dashboard" in the popup and Tools menus, and verify compilation and `plugin.xml` action wiring

## 3. Docs and verification

- [x] 3.1 Update `README.md` actions table and tooltip description for "Ollama dashboard" and the removed footer; verify it matches the UI
- [x] 3.2 Run `scripts/verify-local.sh` and `openspec validate --strict polish-settings-tooltip-dashboard`; verify tests and validation pass
- [x] 3.3 Sync main specs and archive the OpenSpec change

## Workflow follow-up

- Bump the version, commit, push the branch, merge into `main`, publish the release, and update the task journal.
