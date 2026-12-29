---
id: T-01MB138VJJM3GF9B71PAQGD401
handle: T-0140
type: task
title: Approval and review by Interaction Mode
status: draft
revision: 1
created: 2026-12-29T14:29:05.750562986Z
updated: 2026-12-29T14:29:05.750562986Z
author: agent:meta
refs:
  - id: T-01MB138QEDQ1WM5MSEH4DB8EZK
    rel: depends-on
    handle: T-0139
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
  - name: preflight
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: enforcing
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: review
    glob: roadmap/ticket/TICKET-0053-*.md
outputs:
  - path: types/task.schema.json
  - path: tools/task/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Let the mode decide who approves and who reviews. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `start` records the mode of the Run in the Task, `finish` follows it (`decision` item 4); a change of the mode does not affect the Run in progress.
- `finish` of a Preflight that changed the Task ends in `awaiting-approval` in every mode. `at-task approve` is allowed to an Agent only where the mode that applies means without the human (item 6), also for a Task that already awaited approval when the mode changed; otherwise it refuses as today. It is a formality: `at-task` asks for no Review Report and starts none.
- `review submit` counts a stored `human` or `agent+human` as `agent` where the mode means without the human (item 7), by the mode at the submit; `none` stays `none`, and stored values never change. The rework limit raises its Blocker in every mode.
- `supported` keeps the human for `group-detail`, `group-review` and `group-close`.

Builds on the Task before it (the mode that applies, `task-type`) and on the inputs `preflight`, `enforcing` and `review`. Tests: `CliHarness` tests that take a Task from draft to `done` as an Agent under `automatic` and as an ordinary Task under `supported`, the refusals under `co-work` and for each special Task, a mode changed during a Run, during `awaiting-approval` and during `in-review`, and the rework limit. Help texts and README's `task` row follow.

## History

- 2026-12-29T14:29:05.708281266Z r1 agent:meta create content — created
