---
id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
handle: T-0077
type: task
title: P3 review
status: draft
revision: 2
created: 2026-12-01T15:44:26.294816300Z
updated: 2026-12-03T11:01:31.620706900Z
author: agent:meta
refs:
  - id: T-01M8S4B4QNBSZEASGNAWD2Z9V5
    rel: depends-on
    handle: T-0066
  - id: T-01M8S4EKW04379TP7A4231XE46
    rel: depends-on
    handle: T-0076
  - id: T-01M8XRWBQKCWTREXCWBKR1SDB4
    rel: depends-on
    handle: T-0082
group: p3
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-0070-*.md
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-2b-review.md
outputs:
  - path: architecture/roadmap/reviews/phase-3-review.md
rework: 0
attempts: 0
blockers: []
stage: preflight
---
Review P3 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`): check every 'done when' item of the phase file (input `phase`) with evidence (tests, a scratch-Workspace transcript, or the History of this repository's own Tasks: T-0073 to T-0079 went through the Preflight) and the drift between the P3 Tasks and the docs. Write `architecture/roadmap/reviews/phase-3-review.md` with one proposed outcome per finding (fix in P3, defer, accept), in the form of the P2b review (input `example`). Change nothing else; create no Tasks.

## History

- 2026-12-01T15:44:26.257906200Z r1 agent:meta — created
- 2026-12-03T11:01:31.620706900Z r2 agent:meta [open → draft] update content {depends-on} — updated
