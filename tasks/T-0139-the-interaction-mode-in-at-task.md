---
id: T-01MB138QEDQ1WM5MSEH4DB8EZK
handle: T-0139
type: task
title: The Interaction Mode in at-task
status: draft
revision: 1
created: 2026-12-29T14:29:01.521487616Z
updated: 2026-12-29T14:29:01.521487616Z
author: agent:meta
refs:
  - id: T-01MB11W1Q6AQYWS752QG0P7FTZ
    rel: depends-on
    handle: T-0138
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
  - name: model
    glob: roadmap/ticket/TICKET-0007-*.md
  - name: init
    glob: roadmap/ticket/TICKET-0170-*.md
outputs:
  - path: types/task.schema.json
  - path: types/group.schema.json
  - path: tools/task/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Store, set and show the Interaction Mode; its effect on approval and review is the next Task's. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `at-task workmode` as `decision` item 1, for a Task and a Group; an Agent without `--reason` is refused.
- The config key `task.interaction-mode` (`co-work` when absent; any other value than the three is refused) and the field `interaction-mode` in `types/task.schema.json` and `types/group.schema.json` (items 2 and 5: kept when done).
- The field `task-type` (item 3) on `create` and `update`, with its `lint` warning.
- The mode that applies, `interaction: mode, source`, in `show`, `list`, `group show`, `group list`, JSON, Filter Expressions and the data `at-template` gets: the Task before its Group before the config; a `roadmap` Task is always `co-work`; `supported` on an ordinary Task means the same as `automatic`. A mode set on a Group never applies to a Task that details another Group (`modes` item 9): new Groups hold their own `group-detail` Task (item 8), and how `at-task` tells an older one apart is a point for this Task's Preflight.
- Neither `workmode` nor the fields count as a precondition: no Preflight Pin becomes stale by them.
- `at-workspace init` gives the Detail Task it seeds the `task-type` `group-detail` (input `init`).

Builds on the Task model (input `model`). Tests: `CliHarness` tests for setting, clearing, precedence and source, the refusal of an Agent without `--reason`, no new Preflight, and the field kept through `done` and `redo`; a test of `at-workspace init`. README's `task` and `workspace` rows and `CONTEXT.md` follow.

## History

- 2026-12-29T14:29:01.477809181Z r1 agent:meta create content — created
