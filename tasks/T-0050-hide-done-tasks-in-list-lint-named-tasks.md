---
id: T-01M849FXC145WY8SJD9W5928D9
handle: T-0050
type: task
title: Hide finished Tasks in list; lint named entries and templates
status: done
revision: 7
created: 2026-11-23T13:28:26.260829800Z
updated: 2026-11-23T13:54:43.002986300Z
author: agent:meta
refs:
  - id: T-01M841P8D0GMR24V08B1DHJQVD
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
vars:
  project: agent-tools
  kind: creation
  phase: P2b
rework: 0
attempts: 0
blockers: []
order: 34.5
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/078-listing-and-linting-by-name.md
  - name: filters
    glob: architecture/roadmap/tickets/049-filter-expressions.md
  - name: template-tool
    glob: architecture/roadmap/tickets/008-template-tool.md
  - name: stdin
    glob: architecture/roadmap/tickets/064-template-stdin-and-overrides.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: tools-guide
    glob: tools/CLAUDE.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/template/src/main/resources/openapi.yaml
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java
---
Three small behaviour changes asked for by the human between T-0034 and T-0035, as [Listing and linting by name](architecture/roadmap/tickets/078-listing-and-linting-by-name.md) decides (input `decision`). They come before T-0035 so the Readiness refactor starts from a settled `list`. Not a pure refactor: existing tests that expect finished Tasks in `at-task list` get `--all`, and nothing else in them changes.

## What to build

1. **`at-task list`** (078 items 1, 2): Tasks, Sets and Loops in `done` or `cancelled` are left out unless the new flag `--all` is given; a `--filter` never brings them back. Say so in the operation's description, so `--help` shows it. A Group whose entries are all hidden is left out, its `total` counts what is shown. `group list`, `graph`, `progress`, `show` and `next` stay as they are. The change lives in `ReadModel.list` and the `list` operation of `tools/task/src/main/resources/openapi.yaml`.
2. **`at-task lint [<entries>...]`** (078 item 3): one array query parameter `entries` marked `x-cli-rest`, holding Handles or Document IDs of Tasks, Sets, Loops and Groups. Without it, the whole Task List as today; with it, `ReadModel.lint` runs its per-entry checks only for those entries, still resolving dependencies and Groups against the whole list. An unknown ref is not found (exit 3). With errors and arguments, the detail names the entries checked.
3. **`at-template lint [<templates>...]`** (078 item 4, input `stdin`): each argument in the forms of `render --template`: a name along the Template Search Path (`--template-path` first), `path:<file>`, or `-` for stdin, at most once, read through `InvocationContext.stdin()` (an in-process call: exit 2). Arguments and `--dir` together are exit 2; neither keeps today's default. An unknown name or missing file is exit 3. Issues of `-` are reported under `-`; a stdin template needs frontmatter; a file is a partial when its path has a `_partials` segment. Reuse what `render` uses to find a template; `PromptTemplates.lint` gets the selected files instead of only directories.
4. **Docs**: `tools/CLAUDE.md`, where it describes `at-template` (`render`, `which`, `lint`), names the new arguments.

## Tests

Test-first, end to end through `CliHarness` in a scratch Workspace (078 item 6): `at-task list` with and without `--all`, and with `--filter 'state = done'` (empty without `--all`); `at-task lint` of a clean entry, a broken one, a Group and an unknown ref (exit 3); `at-template lint` with a name, `path:<file>`, stdin, a partial, an unknown name (exit 3), `-` twice and `--dir` with an argument (both exit 2). Check the `--format md` output of `list`, `lint` and `at-template lint`.

## History

- 2026-11-23T13:28:26.237975100Z agent:meta — created
- 2026-11-23T13:28:30.930270900Z agent:meta — moved before T-0035
- 2026-11-23T13:39:12.428937200Z agent:meta — updated title, description, inputs, outputs
- 2026-11-23T13:39:25.350704600Z agent:meta — updated title, description, inputs, outputs
- 2026-11-23T13:44:24.496941700Z agent:coder [open → in-progress] — started
- 2026-11-23T13:46:43.931263300Z agent:coder — Parts 1 and 2: list hides done and cancelled unless --all; lint takes entries (exit 3 for unknown ones). SetsAndLoopsCliTest's list helper gets --all.
- 2026-11-23T13:51:08.420636500Z agent:coder — Part 3 and docs: at-template lint takes templates (name, path:, -), exclusive with --dir, unknown exit 3; tools/CLAUDE.md names it. mvn verify green; md output of list, lint and template lint checked.
- 2026-11-23T13:51:10.571079300Z agent:coder [in-progress → in-review] — finished: at-task list hides done and cancelled entries unless --all, at-task lint and at-template lint take what to lint by name (stdin included); beyond the outputs, review ReadModel.lint's selection by entry ID, PromptTemplates.lint(names, stdin, ...) and its split into lintFile/lintText, the new CLI tests in TaskCliTest.ByName and TemplateCliTest, the --all added to SetsAndLoopsCliTest's list helper (the one existing test change, by 078), and the tools/CLAUDE.md line on at-template.; waiting for review
- 2026-11-23T13:54:43.002986300Z human:tsbo [in-review → done] — approved in REVIEW-0038
