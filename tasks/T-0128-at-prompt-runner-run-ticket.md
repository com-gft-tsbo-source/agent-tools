---
id: T-01M9TAN0NHCASJAE3WAA4Z78M8
handle: T-0128
type: task
title: at-prompt-runner run --ticket
status: draft
revision: 1
created: 2026-12-14T13:07:41.380745900Z
updated: 2026-12-14T13:07:41.380745900Z
author: agent:meta
refs:
  - id: T-01M9TAMVHMW88QNTS03E9ZKNB1
    rel: depends-on
    handle: T-0127
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: rescoping
    glob: roadmap/ticket/TICKET-0061-*.md
  - name: cli
    glob: roadmap/ticket/TICKET-0003-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 8 of the phase file (input `phase`): `at-prompt-runner run --ticket <TICKET>` runs a roadmap ticket, as [Re-scoping P3 and P5 to the Roadmap](roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) (input `rescoping`) item 4 and [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) item 7 decide.

- The Prompt comes from `at-template render --ticket`; an agent-driven ticket runs headless as a Run, a human-driven one only with `--interactive`, which starts the AI CLI in the terminal (refused otherwise, exit 5).
- Every ticket Run writes a Run record with `ticket` set and no `task` or `stage`; an interactive one records no tokens when the CLI reports none.
- The ticket's claim, Lease and release go through `at-roadmap` with `--run`.
- Tested with the `stub` adapter on scratch tickets of each kind.

## History

- 2026-12-14T13:07:41.327175700Z r1 agent:meta create content — created
