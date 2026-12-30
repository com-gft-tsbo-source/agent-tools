---
id: T-01MB46VEQC2VYF911ZF83DAAED
handle: T-0168
type: task
title: Close P7
status: draft
revision: 1
created: 2026-12-30T19:29:24.208332571Z
updated: 2026-12-30T19:29:24.208332571Z
author: agent:meta
refs:
  - id: T-01MB46VARQEM8XFZYMB6MPNR62
    rel: depends-on
    handle: T-0167
group: p7
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-7-*.md
  - name: vision
    glob: architecture/VISION.md
outputs:
  - path: architecture/roadmap/phase-7-orchestration-tools.md
  - path: architecture/roadmap/reviews/phase-7-review.md
  - path: architecture/VISION.md
  - path: CLAUDE.md
task-type: group-close
rework: 0
attempts: 0
blockers: []
---
Close P7 as [TICKET-0070](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) and [TICKET-0073](roadmap/ticket/TICKET-0073-closing-p2.md) (input `method`) decide: carry out the outcomes the human gave to the findings of the review (input `review`), write the Status and what was settled while building into the phase file, give every open ticket to a later phase, bring VISION's P7 row and the State line of `CLAUDE.md` up to date, and log the closing on MAP-0001. A fix in code becomes a Task of this Group before the closing. This Task details no other Group: `at-prompt-runner next` shows the next one. If the Transformation Plan has to change, ask the human to supersede it with a Blocker.

## History

- 2026-12-30T19:29:24.150755867Z r1 agent:meta create content — created
