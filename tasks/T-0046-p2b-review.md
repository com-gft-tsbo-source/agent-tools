---
id: T-01M7WX53CZQ93JJZGDG5AZQ63W
handle: T-0046
type: task
title: P2b review
status: open
revision: 1
created: 2026-11-20T16:38:08.048143400Z
updated: 2026-11-20T16:38:08.048143400Z
author: agent:meta
refs:
  - id: T-01M7WX51JD2VTXJV78RSYEBGMF
    rel: depends-on
group: p2b
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: architecture/roadmap/tickets/070-reviewing-a-phase.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: example
    glob: architecture/roadmap/reviews/phase-2-review.md
outputs:
  - path: architecture/roadmap/reviews/phase-2b-review.md
rework: 0
attempts: 0
blockers: []
---
Review P2b as [Reviewing a phase](architecture/roadmap/tickets/070-reviewing-a-phase.md) decides (input `method`): check every 'done when' item of the phase file (input `phase`) with evidence (tests or a scratch-Workspace transcript) and the drift between the P2b Tasks and the docs; take in the findings of the test chart report (input `test-chart`). Write `architecture/roadmap/reviews/phase-2b-review.md` with one proposed outcome per finding (fix in P2b, defer, accept), in the form of the P2 review (input `example`). Change nothing else; create no Tasks. By now the tickets live in the `roadmap` store; read them with `at-roadmap`.

## History

- 2026-11-20T16:38:08.031044100Z agent:meta — created
