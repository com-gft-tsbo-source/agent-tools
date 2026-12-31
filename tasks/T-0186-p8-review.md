---
id: T-01MB6B3WXFM58E69DM72XT9QSR
handle: T-0186
type: task
title: P8 review
status: draft
revision: 2
created: 2026-12-31T15:22:24.051094056Z
updated: 2026-12-31T15:23:17.630279794Z
author: agent:meta
refs:
  - id: T-01MB6B3SWSSJH97Q3DJBRMAZG8
    rel: depends-on
    handle: T-0185
group: p8
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073,0208}-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-7-review.md
  - name: decided
    glob: roadmap/ticket/TICKET-{0055,0159,0210,0211,0212,0213}-*.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: vision
    glob: architecture/VISION.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
outputs:
  - path: architecture/roadmap/reviews/phase-8-review.md
task-type: group-review
rework: 0
attempts: 0
blockers: []
---
Review P8 by the procedure of [The review and the closing of a Group as special Tasks](roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md) items 2 and 5 (input `method`), which amends [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) and [Closing P2](roadmap/ticket/TICKET-0073-closing-p2.md), into `architecture/roadmap/reviews/phase-8-review.md`, in the form of the P7 review (input `example`). You change nothing in the work you review.

1. **Done when**: each item of the phase file's list with a verdict and evidence. The Scan of a generated codebase with 5000 files is run here: record its time and memory.
2. **Drift** between the documents (README, `CONTEXT.md`, VISION, the `CLAUDE.md` files, the contracts) and the code.
3. **Every Task** of the Group, those added later included, and every ticket resolved while building (add them as inputs in the Preflight); the points the Review Reports left open, each checked again; every open ticket with the later phase it belongs to.
4. **The decisions Agents took without the human**, listed where the human sees them.
5. **The findings**, numbered, each with a proposed outcome: fix in the Group, defer to a later phase, or accept. Settle the outcomes with the human before you create any fix Task; without the human your proposals count.
6. **The fix Tasks**: one or more for the findings to be fixed in the Group, each depending on this Task; add each to the `depends-on` of the closing, the last Task of the Group.
7. **What only the human can answer** goes last, into one Blocker. Never answer for the human.

Tests: `mvn verify` once, in a fresh clone; end-to-end runs in scratch Workspaces with the `stub` adapter, never the loop of `at-prompt-runner` on this repository's own Workspace.

## History

- 2026-12-31T15:22:23.998677156Z r1 agent:meta create content — created
- 2026-12-31T15:23:17.629574033Z r2 agent:meta update content {description} — updated
