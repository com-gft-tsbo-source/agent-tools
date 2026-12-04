---
id: T-01M906R78QC7EVG9V9AG08P3CY
handle: T-0097
type: task
title: P4 review
status: draft
revision: 1
created: 2026-12-04T09:39:16.915811400Z
updated: 2026-12-04T09:39:16.915811400Z
author: agent:meta
refs:
  - id: T-01M906R10DA2KASEYKGKBGGAC3
    rel: depends-on
    handle: T-0096
group: p4
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-0070-*.md
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0138-*.md
  - name: decisions
    glob: roadmap/ticket/TICKET-{0094,0102,0119,0133,0134,0137}-*.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md,architecture/CLAUDE.md}'
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-3-review.md
outputs:
  - path: architecture/roadmap/reviews/phase-4-review.md
rework: 0
attempts: 0
blockers: []
---
Review P4 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`): check every 'done when' item of the phase file (input `phase`) with evidence (tests or a scratch-Workspace transcript) and the drift between the P4 Tasks and the docs: the phase file against its Detail and decision tickets (inputs `detailing`, `decision`, `decisions`), README's Tools table, `CONTEXT.md` and the `CLAUDE.md` files against the code (inputs `readme`, `context`, `claude`), and every open ticket on the Map (input `map`) assigned to a later phase. The review covers every Task of Group p4, including Tasks added after the Detailing. Write `architecture/roadmap/reviews/phase-4-review.md` with one proposed outcome per finding (fix in P4, defer, accept), in the form of the P3 review (input `example`). Change nothing else; create no Tasks.

## History

- 2026-12-04T09:39:16.859511100Z r1 agent:meta create content — created
