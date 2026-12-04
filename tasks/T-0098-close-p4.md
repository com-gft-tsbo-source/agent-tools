---
id: T-01M906RP4E0QT3SXM7VEV18QGF
handle: T-0098
type: task
title: Close P4
status: draft
revision: 1
created: 2026-12-04T09:39:32.134128400Z
updated: 2026-12-04T09:39:32.134128400Z
author: agent:meta
refs:
  - id: T-01M906R78QC7EVG9V9AG08P3CY
    rel: depends-on
    handle: T-0097
group: p4
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-0070-*.md
  - name: review
    glob: architecture/roadmap/reviews/phase-4-review.md
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: next-phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
outputs:
  - path: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - path: architecture/roadmap/phase-5-stages-and-dialogues.md
  - path: architecture/roadmap/reviews/phase-4-review.md
  - path: CLAUDE.md
  - path: architecture/VISION.md
rework: 0
attempts: 0
blockers: []
---
Close P4 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), after the human's Review Report on the P4 review Task decided each finding of `architecture/roadmap/reviews/phase-4-review.md` (input `review`):

1. Carry out each finding decided 'fix in P4' that needs no code, or ask the human by Blocker for a Task where it does; name each deferred finding in the phase file it goes to (input `next-phase` for P5) and record the human's decision per finding in the review file.
2. The phase file (input `phase`) gets its Status line: done and reviewed, with the date, and the Tasks and tickets added after the Detailing.
3. `CLAUDE.md`'s State line and VISION's phase table say P4 is done.
4. Log the closing on MAP-0001 with `at-roadmap log`, in the style of the P3 entry, naming the open tickets given to later phases.
5. Checks: at the end `at-doc lint`, `at-task lint` and `at-roadmap lint` are clean and every relative link you wrote resolves.

MAP-0001 is not among the outputs: a Task's outputs reach no Document of the roadmap store.

## History

- 2026-12-04T09:39:32.078806000Z r1 agent:meta create content — created
