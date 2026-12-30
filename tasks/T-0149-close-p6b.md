---
id: T-01MB139ZSCECG87XJCR7PRGFQ0
handle: T-0149
type: task
title: Close P6b
status: draft
revision: 4
created: 2026-12-29T14:29:42.832367920Z
updated: 2026-12-30T18:23:23.553762345Z
author: agent:meta
refs:
  - id: T-01MB139V141TZHFG80PT80JEQA
    rel: depends-on
    handle: T-0148
  - id: T-01MB30BCTECF4MJ6RF2030C1G6
    rel: depends-on
    handle: T-0154
  - id: T-01MB432EVXR3T4A6AHH9A6H8XW
    rel: depends-on
    handle: T-0155
group: p6b
role: meta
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
  - name: review
    glob: architecture/roadmap/reviews/phase-6b-review.md
  - name: plan-rules
    glob: roadmap/ticket/TICKET-0069-*.md
  - name: next-phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: vision
    glob: architecture/VISION.md
outputs:
  - path: architecture/roadmap/phase-6b-interaction-modes.md
  - path: architecture/roadmap/reviews/phase-6b-review.md
  - path: architecture/roadmap/phase-7-orchestration-tools.md
  - path: architecture/VISION.md
  - path: CLAUDE.md
rework: 0
attempts: 0
blockers: []
task-type: group-close
---
Close P6b as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), with the outcomes the human decided for the findings of `architecture/roadmap/reviews/phase-6b-review.md` (input `review`). No code changes.

1. Carry out the findings to be fixed here, give the deferred ones to their phase files and fill the Decision lines of the review file.
2. P7's phase file (input `next-phase`) says that the loop needs a review Run for a Task without the human, which `at-prompt-runner run` does not have ([Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 16, input `decision`).
3. When everything that needs no human is done, raise one Blocker asking the human for `! dist/bin/at-doc supersede <Plan> --revision <n>` on the approved Transformation Plan (PLAN-0004 when this was written), as [The framework's Transformation Plan](roadmap/ticket/TICKET-0069-the-framework-s-transformation-plan.md) (input `plan-rules`) says. Then edit the draft: the Group `p6b: P6b - Interaction Modes` between `p6` and `p7`, depending on `p6`, goal and scope from the phase file (input `phase`); `p7` depends on `p6b`; its `derives-from` ref names this Task. Record it with `at-doc revise`, check it with `at-doc lint` and `at-doc submit` it; the human approves it after this Task's review.
4. The phase file gets its Status line, `CLAUDE.md`'s State line and VISION's phase table (input `vision`) say that P6b is done and reviewed.

No Task details the next phase: 'Detail P7' (T-0136) waits for this one in the Group `p7`. Checks: `at-task lint`, `at-roadmap lint` and `at-doc lint` are clean, and every relative link written resolves. The finish summary names the draft and the command that approves it.

## History

- 2026-12-29T14:29:42.788832375Z r1 agent:meta create content — created
- 2026-12-30T08:16:40.702665012Z r2 agent:meta update content {depends-on} — updated
- 2026-12-30T09:58:42.260324225Z r3 agent:meta update content {task-type} — updated
- 2026-12-30T18:23:23.553166271Z r4 agent:meta update content {depends-on} — updated
