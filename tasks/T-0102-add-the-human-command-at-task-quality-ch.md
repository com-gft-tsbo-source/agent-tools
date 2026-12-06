---
id: T-01M96HADV336YMR3CB0XZDKDS0
handle: T-0102
type: task
title: Add the human command at-task quality-check
status: draft
revision: 1
created: 2026-12-06T20:39:25.799124091Z
updated: 2026-12-06T20:39:25.799124091Z
author: agent:meta
refs:
  - id: T-01M96HAATK0GBSCF7MQB73AY4T
    rel: depends-on
    handle: T-0101
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
  - name: preflight-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: findings
    glob: roadmap/ticket/TICKET-0019-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 3 of the phase file (input `phase`): the human command `at-task quality-check <task> --revision n [--reason]` of [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 7 (input `stages`), as [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) item 4 decides. Only for a Task with a Quality-check block. On `open` after Execute it sets `stage: quality-check`; on `in-review` and `done` it keeps the status and stores `stage: quality-check`, so dependants do not wait again; `next` hands the Task out, and `start` moves it to `in-progress · quality-check` and stores the status it came from in `check-return`, written only through the one value. Notes return the Task to `check-return`, documented by the Finding; errors send it to `open` (Execute) with `rework` + 1. Any other state is exit 5. Not an Agent Command.

Tests: the command on `open`, `in-review` and `done`, with notes and with errors, the dependants of a `done` Task staying ready, the refusals, `check-return` absent after the return. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:25.752371417Z r1 agent:meta create content — created
