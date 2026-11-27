---
id: TICKET-01M8EGSPYGXHQCECVDS6ZP57XE
handle: TICKET-0078
type: ticket
title: Listing and linting by name
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
    rel: amends
    handle: TICKET-0008
  - id: TICKET-01M8EGSPYCA78SWKQ8HQY8DPT5
    rel: amends
    handle: TICKET-0049
  - id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
    rel: amends
    handle: TICKET-0059
kind: grilling
gist: 'T-0050, before T-0035: `at-task list` hides `done` and `cancelled` entries
  unless `--all` (a filter never brings them back); `at-task lint [<entries>...]`
  and `at-template lint [<templates>...]` (name, `path:`, `-`; exclusive with `--dir`)
  lint what they are given, unknown ones exit 3; `at-roadmap lint` takes refs from
  the start.'
resolved: 2026-11-27T12:48:31.621832000Z
---
# Listing and linting by name

## Question

Detailing T-0050, two small changes the human asked for between T-0034 and T-0035: `at-task list` should not list done Tasks by default, and the `lint` command of every Tool should take the things to lint by name. `at-doc`, `at-spec` and `at-review` already take `lint [<documents>...]`; `at-task lint` always checks the whole Task List and `at-template lint` takes only `--dir`. Open: which states are hidden and how they come back, which commands follow, what a name is for each `lint`, and how a template is given.

## Resolution

Grilled with the human on 2026-11-23. Amends [Filter Expressions](TICKET-0049-filter-expressions.md) (the default of `at-task list`), [Template Tool](TICKET-0008-template-tool-syntax-and-features.md) (`lint` takes templates) and [The roadmap contract](TICKET-0059-the-roadmap-contract.md) (`lint` takes refs). No new term, no ADR. Not a pure refactor: tests that expect finished Tasks in `list` get `--all`.

1. **`at-task list` hides finished entries**: Tasks, Sets and Loops in `done` or `cancelled` are left out; `--all` shows them, as `at-doc list --all` shows `superseded`. A `--filter` never brings them back, whatever it names (the rule of 049 for `superseded`), so `list --filter 'state = done'` needs `--all`; `--help` says so. A Group whose entries are all hidden is left out, as one without matches is today; its `total` counts what is shown.
2. **Only `list`**: `group list` keeps counting every state, `graph` keeps drawing finished Tasks (dependencies run through them); `progress`, `show` and `next` are unchanged.
3. **`at-task lint [<entries>...]`**: Handles or Document IDs of Tasks, Sets, Loops and Groups, one array query parameter marked `x-cli-rest`, as in `at-doc lint`. Without arguments the whole Task List, as today; with arguments the same per-entry checks for those entries only (the checks resolve dependencies and Groups against the whole list, as before). An unknown ref is not found (exit 3). With errors, the detail names the entries checked instead of "The Task List has errors." when arguments are given.
4. **`at-template lint [<templates>...]`**: each argument in the forms of `render --template` ([Templates from stdin and overrides in at-template render](TICKET-0064-templates-from-stdin-and-overrides-in-at.md)): a name looked up along the Template Search Path (`--template-path` first), `path:<file>`, or `-` for stdin, at most once. Arguments and `--dir` together are a usage error (exit 2); neither checks `prompts/` of the Workspace and the installation, as today. An unknown name or a missing file is not found (exit 3). `-` in an in-process call is exit 2, as in `render`; its issues are reported under `-`, and it is checked as a template, so it needs frontmatter. A file is a partial when its path has a `_partials` segment, as today.
5. **`at-roadmap lint [<refs>...]`**: the roadmap store's `lint` takes Handles or Document IDs from the start, with the rules of `at-doc lint`.
6. **Tests**, end to end through `CliHarness` in a scratch Workspace: `list` with and without `--all`, and with `--filter 'state = done'`; `lint` of named entries (one clean, one broken, one unknown: exit 3) and of a Group; `at-template lint` with a name, `path:`, stdin, a partial, an unknown name (exit 3) and `--dir` with an argument (exit 2). The `--format md` output of each changed command is checked.
7. **Building it**: T-0050, before T-0035, so the Readiness refactor starts from a settled `list`.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/078-listing-and-linting-by-name.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.621832000Z r1 agent:author — imported
