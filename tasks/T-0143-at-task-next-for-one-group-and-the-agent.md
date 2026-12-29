---
id: T-01MB1396QCYXESQN52D6RZCB5D
handle: T-0143
type: task
title: at-task next for one Group, and the Agent steps
status: draft
revision: 1
created: 2026-12-29T14:29:17.168197530Z
updated: 2026-12-29T14:29:17.168197530Z
author: agent:meta
refs:
  - id: T-01MB139307KR73E6A84YNDDKH8
    rel: depends-on
    handle: T-0142
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: enforcing
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Limit `at-task next` to a Group and hand out what an Agent can approve or review. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `at-task next --group <key>` with the exits of `decision` item 10: 0, 10, 11, 14 for that Group; an open Blocker anywhere still stops the line; a Group that waits for a Task outside it exits 10 and names that Task.
- A Task in `awaiting-approval` or `in-review` whose step an Agent may do under the mode that applies is handed out with exit 0 and `action: approve` or `action: review`, before a new Ready Task, with and without `--group` (item 11). `--claim` starts nothing for it. Where the human does the step, `waiting-for-human` lists it as today.
- `at-prompt-runner next` passes `action` on; `at-workspace status`, which uses the same use case, shows it.

Builds on Tasks 1 and 2 of the Group and on the inputs `enforcing` and `drafts`. Tests: `CliHarness` tests for every exit with `--group`, a Blocker in another Group, a wait on a Task outside the Group, and both actions in each mode, also through `at-prompt-runner next`. Help texts and README's rows `task`, `prompt-runner` and `workspace` follow.

## History

- 2026-12-29T14:29:17.125287478Z r1 agent:meta create content — created
