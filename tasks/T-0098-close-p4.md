---
id: T-01M906RP4E0QT3SXM7VEV18QGF
handle: T-0098
type: task
title: Close P4
status: done
revision: 9
created: 2026-12-04T09:39:32.134128400Z
updated: 2026-12-09T13:30:20.557311900Z
author: agent:meta
refs:
  - id: T-01M906R78QC7EVG9V9AG08P3CY
    rel: depends-on
    handle: T-0097
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: input
    handle: TICKET-0070
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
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
  - path: architecture/README.md
  - path: CONTEXT.md
  - path: tools/CLAUDE.md
  - path: architecture/roadmap/phase-6-the-new-tools.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Close P4 as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), after the human's Review Report on the P4 review Task decided each finding of `architecture/roadmap/reviews/phase-4-review.md` (input `review`):

1. Carry out each finding decided 'fix in P4' that needs no code, or ask the human by Blocker for a Task where it does. The docs fixes are folded in here: finding 2 (README's Tools table: the P4 flags of `task`, `doc`, `review` and `roadmap`), finding 4 (`CONTEXT.md`: the Preflight Pin with the Detail tickets naming the Task and the exception for its own Runs; Lease: tickets carry Leases too) and finding 5 (`tools/CLAUDE.md`: `Items`, `SourcesSection`, the `StorePolicy` body hook, `x-required-from`). Name each deferred finding and open ticket in the phase file it goes to: TICKET-0141 (finding 3) to P6 (`phase-6-the-new-tools.md`), TICKET-0140 (finding 6) to P5 (input `next-phase`). Rewrite each Decision line of the review file in the form of the P3 review, outcome and where it was settled (e.g. `Decision: fix in P4, done in T-0098.`), keeping the outcome the human accepted.
2. The phase file (input `phase`) gets its Status line: done and reviewed, with the date, and the Tasks and tickets added after the Detailing.
3. `CLAUDE.md`'s State line and VISION's phase table say P4 is done.
4. Log the closing on MAP-0001 with `at-roadmap log`, in the style of the P3 entry, naming the open tickets given to later phases.
5. Checks: at the end `at-doc lint`, `at-task lint` and `at-roadmap lint` are clean and every relative link you wrote resolves.

MAP-0001 is not among the outputs: a Task's outputs reach no Document of the roadmap store.

## History

- 2026-12-04T09:39:32.078806000Z r1 agent:meta create content — created
- 2026-12-06T20:02:01.036252381Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-06T20:03:14.752967986Z r3 agent:meta refine content {description, outputs} — refined
- 2026-12-06T20:03:16.563818486Z agent:meta log lifecycle — Preflight Q1 [Task]: docs fixes of findings 2, 4, 5 folded in at the human's request; outputs add architecture/README.md, CONTEXT.md, tools/CLAUDE.md
- 2026-12-06T20:03:18.837666452Z agent:meta log lifecycle — Preflight Q2 [Task]: TICKET-0141 (finding 3) goes to P6; output phase-6-the-new-tools.md
- 2026-12-06T20:03:21.007224094Z agent:meta log lifecycle — Preflight Q3 [Task]: TICKET-0140 (finding 6) goes to P5
- 2026-12-06T20:03:23.252037834Z agent:meta log lifecycle — Preflight Q4 [Task]: CONTEXT.md Lease gets one clause that tickets carry Leases too
- 2026-12-06T20:03:25.475874520Z agent:meta log lifecycle — Preflight Q5 [Task]: the Decision lines are rewritten in the P3 form, outcome and where settled
- 2026-12-06T20:03:29.077713339Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight folded the docs fixes (findings 2, 4, 5) into T-0098 with three more outputs, placed TICKET-0141 in P6 and TICKET-0140 in P5, and set the P3 form for the Decision lines.; waiting for approval
- 2026-12-06T20:04:57.903001882Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-06T20:05:06.805132849Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-06T20:06:37.416754900Z agent:meta log lifecycle — Docs fixes of findings 2, 4, 5 done; TICKET-0140 named in P5, TICKET-0141 in P6; Decision lines rewritten; Status line, State line, VISION row; MAP-0001 logged; lints 0 errors (at-task: 5 leftover-stage warnings, P3 finding 19), all relative links resolve
- 2026-12-06T20:06:40.621806189Z r7 agent:meta [in-progress → in-review] finish lifecycle — finished: Closed P4: Status line, Decision lines in the P3 form, State line and VISION row, MAP-0001 entry, TICKET-0140 to P5 and TICKET-0141 to P6, and the folded docs fixes in README's Tools table, CONTEXT.md (Preflight Pin, Lease) and tools/CLAUDE.md; reviewers should check those three docs against the help texts, and note that at-task lint keeps the five accepted leftover-stage warnings.; waiting for review
- 2026-12-06T20:08:03.871580057Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0096
- 2026-12-09T13:30:20.557311900Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
