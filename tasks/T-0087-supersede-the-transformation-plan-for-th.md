---
id: T-01M906PHD8PNWSZ7PP9SZK1A1N
handle: T-0087
type: task
title: Supersede the Transformation Plan for the new phase list
status: done
revision: 9
created: 2026-12-04T09:38:21.754489500Z
updated: 2026-12-09T13:30:20.312295600Z
author: agent:meta
refs:
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M906GFE3NZGBP5YR2H7QBKSP
    rel: input
    handle: TICKET-0138
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGZR8ATRJQ4XA389N4
    rel: input
    handle: TICKET-0069
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: PLAN-01M7WAYG70TPV492HHEM4C59AX
    rel: input
    handle: PLAN-0001
    via:
      - id
    pins:
      preflight:
        revision: 4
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
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0138-*.md
  - name: plan
    id: PLAN-0001
  - name: phases
    glob: architecture/roadmap/phase-*.md
  - name: plan-rules
    glob: roadmap/ticket/TICKET-0069-*.md
outputs:
  - type: transformation-plan
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
The Group list of the Transformation Plan (input `plan`) changed with [Tools first: renumbering the phases after P3](roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) (input `decision`), so it is superseded, as its section Rolling wave and [The framework's Transformation Plan](roadmap/ticket/TICKET-0069-the-framework-s-transformation-plan.md) (input `plan-rules`) say.

1. `supersede` is a human command. Unless a draft successor of PLAN-0001 exists (`at-doc list --type transformation-plan`), run `at-task blocker add` asking the human to run `! dist/bin/at-doc supersede PLAN-0001 --revision <n>`, with `n` its current revision; this ends your Run.
2. In the draft, change only the section Groups, the Purpose's mentions of phases and its `derives-from` reference: the Groups `p2`, `p2b`, `p3` (P3 - Preflight and ticket waits, linking `phase-3-preflight-and-waits.md`) and `p4` to `p13` in Planned Order, each with the goal, a scope outline, its dependencies and the link to its phase file (input `phases`), taken from the phase files; the `derives-from` reference to T-0009, copied by the supersede, is replaced by one to T-0087 (the supersedes chain still leads to T-0009); Before this Plan and Rolling wave stay as they are.
3. Record the edit with `at-doc revise`, check with `at-doc lint`, and `at-doc submit` it. The human approves it with `! dist/bin/at-doc approve <draft> --revision <n>` after the review of this Task (at-spec covers only specs and ADRs); name that command in the finish summary.

## History

- 2026-12-04T09:38:21.712580700Z r1 agent:meta create content — created
- 2026-12-04T09:59:03.826721900Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-04T10:00:31.081417300Z r3 agent:meta refine content {description} — refined
- 2026-12-04T10:00:34.048061600Z agent:meta log lifecycle — Preflight decision: PLAN-0002's derives-from T-0009 (copied by supersede) is replaced by derives-from T-0087; the supersedes chain still leads to T-0009.
- 2026-12-04T10:00:37.989673700Z agent:meta log lifecycle — Preflight decision: the human approves the Plan with at-doc approve (at-spec covers only specs and ADRs), named in the finish summary.
- 2026-12-04T10:00:48.460409300Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: the draft PLAN-0002 exists already; refined step 2 to replace its derives-from T-0009 by T-0087 and step 3 to name at-doc approve instead of at-spec approve.; waiting for approval
- 2026-12-04T10:01:19.025120800Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T10:01:33.665506100Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-04T10:02:58.782587300Z agent:meta log lifecycle — Revised PLAN-0002: Groups p2..p13 from the phase files, Purpose's generic prompts from p9, derives-from T-0087; at-doc lint clean.
- 2026-12-04T10:03:11.572971100Z r7 agent:meta [in-progress → in-review] finish lifecycle — finished: PLAN-0002 (in review, r3) supersedes PLAN-0001 with Groups p2..p13 from the phase files, generic prompts from p9 and derives-from T-0087; review the Depends on lines read from the phase files (p8 on p6, p11 on p7 and p10, p12 on p8 and p11 and not p13, p13 on p12), then approve with: dist/bin/at-doc approve PLAN-0002 --revision 3.; waiting for review
- 2026-12-04T10:36:17.857578600Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0085
- 2026-12-09T13:30:20.312295600Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
