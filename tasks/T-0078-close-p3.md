---
id: T-01M8S4ERR8QJQJK7T6JJ1E59R6
handle: T-0078
type: task
title: Close P3
status: draft
revision: 2
created: 2026-12-01T15:44:28.951486300Z
updated: 2026-12-03T14:35:47.939188400Z
author: agent:meta
refs:
  - id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
    rel: depends-on
    handle: T-0077
  - id: T-01M8Y59K5YNW5TAMMX60NZZVH8
    rel: depends-on
    handle: T-0084
  - id: T-01M8Y59R6J0EKZKD8QTBCW1X4X
    rel: depends-on
    handle: T-0085
  - id: T-01M8Y59YJ9TMWPWXSS6RM8RN39
    rel: depends-on
    handle: T-0086
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-0070-*.md
  - name: example
    glob: roadmap/ticket/TICKET-0118-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
outputs:
  - path: architecture/roadmap/phase-3-preflight-and-waits.md
  - path: architecture/roadmap/reviews/phase-3-review.md
  - path: CLAUDE.md
  - path: architecture/VISION.md
rework: 0
attempts: 0
blockers: []
---
Close P3 after the human's decision on the [P3 review](architecture/roadmap/reviews/phase-3-review.md) (input `review`), following [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) item 7 and the closing of P2b ([Detailing the P2b closing](roadmap/ticket/TICKET-0118-detailing-the-p2b-closing.md), input `example`): fill each Decision line of the review file; carry out what the decisions ask (deferred findings go to the phase file of P3b or later, a fix becomes a Task of this Group before this one); add the Status line under the goal of the phase file; the State line of `CLAUDE.md` names P3 as done and reviewed; mark P3 done in `architecture/VISION.md`; log the closing on MAP-0001 with `at-roadmap log`, in the style of the P2b entry. The Preflight of this Task settles with the human what the review's decisions leave open. Check that every relative link you wrote resolves and that `at-doc lint` and `at-roadmap lint` are clean.

MAP-0001 is not among the outputs: a Task's outputs reach no Document of the roadmap store.

## History

- 2026-12-01T15:44:28.904113600Z r1 agent:meta — created
- 2026-12-03T14:35:47.939188400Z r2 agent:meta [open → draft] update content {depends-on} — updated
