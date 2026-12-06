---
id: T-01M96HAYQMS2YNEMNNKERDQFRS
handle: T-0108
type: task
title: P5 review
status: draft
revision: 1
created: 2026-12-06T20:39:43.096539386Z
updated: 2026-12-06T20:39:43.096539386Z
author: agent:meta
refs:
  - id: T-01M96HAVVPKEJ6BD0WYCNH301W
    rel: depends-on
    handle: T-0107
group: p5
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: decisions
    glob: roadmap/ticket/TICKET-{0033,0057,0080,0132,0140}-*.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md,architecture/CLAUDE.md}'
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-4-review.md
outputs:
  - path: architecture/roadmap/reviews/phase-5-review.md
rework: 0
attempts: 0
blockers: []
---
Review P5 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`): check every 'done when' item of the phase file (input `phase`) with evidence (tests or a scratch-Workspace transcript) and the drift between the P5 Tasks and the docs: the phase file against its Detail and decision tickets (inputs `detailing`, `decision`, `decisions`), README's Tools table, `CONTEXT.md` and the `CLAUDE.md` files against the code (inputs `readme`, `context`, `claude`), and every open ticket on the Map (input `map`) assigned to a later phase. The review covers every Task of Group p5, including Tasks added after the Detailing. Write `architecture/roadmap/reviews/phase-5-review.md` with one proposed outcome per finding (fix in P5, defer, accept), in the form of the P4 review (input `example`). Change nothing else; create no Tasks.

## History

- 2026-12-06T20:39:43.060486057Z r1 agent:meta create content — created
