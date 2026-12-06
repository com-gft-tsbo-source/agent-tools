---
id: T-01M96HASCEGN9S7Z4WCW8V7HPB
handle: T-0106
type: task
title: Make the Blocker answer optional
status: draft
revision: 1
created: 2026-12-06T20:39:37.617625514Z
updated: 2026-12-06T20:39:37.617625514Z
author: agent:meta
refs:
  - id: T-01M96HAPJX9SC09YR0VGY579GN
    rel: depends-on
    handle: T-0105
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
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 7 of the phase file (input `phase`), [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) item 16 (input `drafts`): `at-task blocker resolve` takes `--answer` optionally. Without one, History says "resolved" and nothing of the Blocker goes into the next Prompt; with one, as today.

Tests: both forms, the History lines, the next Prompt with and without the answer, the help text. Update `CONTEXT.md`, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:37.582650709Z r1 agent:meta create content — created
