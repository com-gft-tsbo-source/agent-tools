---
id: T-01M9TAP34NJ4JX5133DFTQDKJK
handle: T-0134
type: task
title: P6 review
status: draft
revision: 1
created: 2026-12-14T13:08:16.680036700Z
updated: 2026-12-14T13:08:16.680036700Z
author: agent:meta
refs:
  - id: T-01M9TANRHF1T1TFPBPGC3F71RQ
    rel: depends-on
    handle: T-0132
group: p6
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: fixes
    glob: roadmap/ticket/TICKET-{0141,0146,0147,0154}-*.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md,architecture/CLAUDE.md}'
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-5b-review.md
outputs:
  - path: architecture/roadmap/reviews/phase-6-review.md
rework: 0
attempts: 0
blockers: []
---
Review P6 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`): check every 'Done when' item of the phase file (input `phase`) with evidence (tests or a scratch-Workspace transcript) and the drift between the P6 Tasks and the docs: the phase file against its Detail and decision tickets (inputs `detailing`, `decision`, `fixes`), README's Tools table, `CONTEXT.md` and the `CLAUDE.md` files against the code (inputs `readme`, `context`, `claude`), and every open ticket on the Map (input `map`) assigned to a later phase. The review covers every Task of Group p6, including Tasks and tickets added after the Detailing. Write `architecture/roadmap/reviews/phase-6-review.md` with one proposed outcome per finding (fix in P6, defer, accept), in the form of the P5b review (input `example`). Change nothing else; create no Tasks.

## History

- 2026-12-14T13:08:16.630832500Z r1 agent:meta create content — created
