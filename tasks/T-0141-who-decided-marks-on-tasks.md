---
id: T-01MB138ZAFKRFVN83NW08BSSNR
handle: T-0141
type: task
title: 'Who decided: marks on Tasks'
status: draft
revision: 1
created: 2026-12-29T14:29:09.587553995Z
updated: 2026-12-29T14:29:09.587553995Z
author: agent:meta
refs:
  - id: T-01MB138VJJM3GF9B71PAQGD401
    rel: depends-on
    handle: T-0140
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
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
---
Record each decision of a Task with who made it and in which kind of session (`decision` item 8). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `at-task log` takes `--decided-by user|agent` and `--session grilling|detailing`; one without the other is a usage error (exit 2).
- The Tool writes the fixed prefix, e.g. `decision [user, grilling]: `, into the History line; the line stays `lifecycle`.
- `show` lists the decisions as `decisions` (mark, session, text, instant), `progress` counts them per mark; both also with `--format md`.

Builds on the Task model (input `model`) and the History in `common`. Tests: `CliHarness` tests for the prefix, the refusals, `show` and `progress`; a plain `log` whose message only looks like the prefix is no decision, or is refused, as the Preflight settles. Help texts, README's `task` row and `CONTEXT.md` follow.

## History

- 2026-12-29T14:29:09.536712330Z r1 agent:meta create content — created
