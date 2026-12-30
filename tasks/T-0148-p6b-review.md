---
id: T-01MB139V141TZHFG80PT80JEQA
handle: T-0148
type: task
title: P6b review
status: draft
revision: 4
created: 2026-12-29T14:29:37.960216726Z
updated: 2026-12-30T09:58:37.154043296Z
author: agent:meta
refs:
  - id: T-01MB139PTJ4P9TTNT7AEDF1DJM
    rel: depends-on
    handle: T-0147
group: p6b
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md,architecture/CLAUDE.md}'
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-6-review.md
  - name: clarifications
    glob: roadmap/ticket/TICKET-0192-*.md
  - name: building
    glob: roadmap/ticket/TICKET-0194-*.md
outputs:
  - path: architecture/roadmap/reviews/phase-6b-review.md
rework: 0
attempts: 0
blockers: []
task-type: group-review
---
Review P6b as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`): check every 'Done when' item of the phase file (input `phase`) with evidence (tests or a scratch-Workspace transcript) and the drift between the Tasks and the docs: the phase file against its tickets (inputs `modes`, `decision`, `detailing`), README's Tools table, `CONTEXT.md` and the `CLAUDE.md` files against the code (inputs `readme`, `context`, `claude`), and every open ticket on the Map (input `map`) assigned to a later phase; for one no phase file names, propose the phase that takes it. The review covers every Task of the Group, including Tasks and tickets added after the Detailing. List the follow-ups known for the closing as findings with the proposed outcome 'fix in P6b': superseding the Transformation Plan for the Group `p6b`, and the review Run in P7's phase file. Write `architecture/roadmap/reviews/phase-6b-review.md` with one proposed outcome per finding (fix in P6b, defer, accept), in the form of the P6 review (input `example`). Change nothing else; create no Tasks.

## History

- 2026-12-29T14:29:37.913086166Z r1 agent:meta create content — created
- 2026-12-29T20:07:46.843195951Z r2 agent:meta update content {inputs} — updated
- 2026-12-29T21:01:16.427527617Z r3 agent:meta update content {inputs} — updated
- 2026-12-30T09:58:37.153559276Z r4 agent:meta update content {task-type} — updated
