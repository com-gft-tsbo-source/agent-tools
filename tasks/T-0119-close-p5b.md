---
id: T-01M9D461SHN8ME3Z9RQEZ8SS1H
handle: T-0119
type: task
title: Close P5b
status: done
revision: 12
created: 2026-12-09T10:04:31.949534600Z
updated: 2026-12-10T10:19:40.187446500Z
author: agent:meta
refs:
  - id: T-01M9D45QFAV1M0FHKZFE62NH61
    rel: depends-on
    handle: T-0118
  - id: T-01M9FGJ4XYH8N5WBRS8NNQBNKN
    rel: depends-on
    handle: T-0120
  - id: REVIEW-01M9FFFY04XGEA0CJFPZKFYBQY
    rel: input
    handle: REVIEW-0115
    via:
      - id
    pins:
      preflight:
        revision: 3
  - id: PLAN-01M907TJDXFAB382AHFJ4BFS91
    rel: input
    handle: PLAN-0002
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: input
    handle: TICKET-0070
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYGQRKESWS4SEEJ6HS0
    rel: input
    handle: TICKET-0073
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: input
    handle: TICKET-0151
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
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: detailed-by
    handle: TICKET-0151
    pins:
      preflight:
        revision: 3
group: p5b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: detail
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: review
    glob: architecture/roadmap/reviews/phase-5b-review.md
  - name: report
    id: REVIEW-0115
  - name: example
    glob: architecture/roadmap/reviews/phase-5-review.md
  - name: plan
    id: PLAN-0002
  - name: plan-rules
    glob: roadmap/ticket/TICKET-0069-*.md
  - name: next-phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
outputs:
  - path: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - path: architecture/roadmap/reviews/phase-5b-review.md
  - path: CONTEXT.md
  - path: architecture/README.md
  - path: CLAUDE.md
  - path: architecture/VISION.md
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'Finding 12 needs a draft successor of PLAN-0002, and supersede is a
      human command: please run ''! dist/bin/at-doc supersede PLAN-0002 --revision
      4'', then resolve this Blocker.'
    raised-by: agent:meta
    raised: 2026-12-10T10:01:35.651337000Z
    resolved-by: human:tsbo
    resolved: 2026-12-10T10:06:57.398687200Z
preflight-validation:
  revision: 5
  policy: v1
---
Close P5b as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`), after the human's Review Report REVIEW-0115 (input `report`) on the P5b review Task decided each finding of `architecture/roadmap/reviews/phase-5b-review.md` (input `review`); that acceptance is the proposal I0's criterion 8, "Human accepts I0" ([Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) item 4). REVIEW-0115 decided all 13 findings as proposed: 1 to 3 and 12 are fixed in this Task, 4 to 6 were fixed in T-0120 (REVIEW-0116), 7 to 11 and 13 are accepted, none is deferred.

1. Carry out the findings fixed here, none of which needs code:
   - Finding 1: the phase file (input `phase`) names [No ordinary Pin on a Materialized Reference](roadmap/ticket/TICKET-0153-no-ordinary-pin-on-a-materialized-refere.md) under "Pins in refs" and in deliverable 3, and T-0112 (Detail P5b) in the Group.
   - Finding 2: `CONTEXT.md`'s Pin (input `context`) reads "carried by `reviews` refs and refs to a draft Document, except the refs of a tool-owned rel".
   - Finding 3: README's Tools table (input `readme`): the `doc` row gets the Pin Contexts, `via` and the refusal of a Task's tool-owned refs; the `task` row the `lint` error for the legacy field `preflight-pin`; the `migrate` row its exits (`--apply` without `--report` exit 2, an existing report exit 5, a Task the guard refuses exit 5, in a dry run too). Check each against the contracts and `--help`.
   - Finding 12: supersede PLAN-0002 (input `plan`) with a Group `p5b`, as its section Rolling wave and [The framework's Transformation Plan](roadmap/ticket/TICKET-0069-the-framework-s-transformation-plan.md) (input `plan-rules`) say. `supersede` is a human command: unless a draft successor of PLAN-0002 exists (`at-doc list --type transformation-plan`), run `at-task blocker add` asking the human to run `! dist/bin/at-doc supersede PLAN-0002 --revision <n>`, with `n` its current revision; this ends your Run. In the draft change only the section Groups and the `derives-from` reference: add `p5b: P5b - Reference-native Preflight Pins` between `p5` and `p6`, with the goal, a scope outline, Depends on `p5` and the link to its phase file, taken from the phase file; `p6` then depends on `p5b`; the `derives-from` reference to T-0087, copied by the supersede, is replaced by one to T-0119 (the supersedes chain still leads to T-0087). Purpose, Before this Plan and Rolling wave stay as they are. Record the edit with `at-doc revise`, check with `at-doc lint`, and `at-doc submit` it. The human approves it with `! dist/bin/at-doc approve <draft> --revision <n>` after the review of this Task; name that command and the draft's Handle in the finish summary.
2. No finding was deferred: no ticket is created, and nothing is added under "To add detail" of the P6 phase file (input `next-phase`).
3. Rewrite each Decision line of the review file in the form of the P5 review (input `example`): outcome and where it was settled (fix in P5b, done in T-0119 or T-0120 with its Review Report; accepted in REVIEW-0115).
4. The phase file gets its Status line, in the form of the P5 phase file's: done and reviewed by the human, with the date, the fixed findings, the deferred ones (none), the accepted choices, and the Tasks and tickets added after the Detailing (the fix Task T-0120; TICKET-0152 and TICKET-0153).
5. `CLAUDE.md`'s State line and VISION's phase table say P5b is done. Name in the finish summary that the fog patch "Impact handling (proposal I1–I7)" on `MAP-0001` can now be charted (0149 item 5), and that [Replacement characters from another clone](roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) stays a prerequisite of detailing P6 (T-0110).

## History

- 2026-12-09T10:04:31.887575700Z r1 agent:meta create content — created
- 2026-12-10T08:19:29.739747700Z r2 agent:meta update content {depends-on} — updated
- 2026-12-10T09:12:18.247066800Z r3 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-10T09:51:59.390537900Z r4 agent:meta refine content {description, inputs, outputs} — refined
- 2026-12-10T09:52:10.363586500Z agent:meta log lifecycle — Preflight Q1: finding 12 supersedes PLAN-0002 as T-0087 did PLAN-0001 (human supersede, Blocker if no draft; Groups gain p5b, p6 depends on p5b, derives-from T-0119; revise, lint, submit; human approves) (human)
- 2026-12-10T09:52:15.642733500Z agent:meta log lifecycle — Preflight Q2: inputs report=REVIEW-0115, example=phase-5-review.md, plan=PLAN-0002, plan-rules=TICKET-0069 added; outputs CONTEXT.md and architecture/README.md added (human)
- 2026-12-10T09:52:20.974150100Z agent:meta log lifecycle — Preflight Q3: description spells out findings 1-3 and 12, names 4-6 as done in T-0120, and step 2 as none deferred (human)
- 2026-12-10T09:52:30.036427300Z r5 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: finding 12's supersede of PLAN-0002 detailed as T-0087's, inputs REVIEW-0115, the P5 review, PLAN-0002 and TICKET-0069 and outputs CONTEXT.md and README added, the findings fixed here spelled out; waiting for approval
- 2026-12-10T09:59:08.716195400Z r6 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-10T09:59:32.381334200Z r7 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-10T10:01:24.766312000Z agent:meta log lifecycle — Findings 1-3 fixed (phase file names TICKET-0153 and T-0112, CONTEXT Pin, README doc/task/migrate rows checked against the contracts and --help); review Decision lines, phase Status line, CLAUDE.md State and VISION table written
- 2026-12-10T10:01:35.655342900Z r8 agent:meta [in-progress → open] blocker add lifecycle — blocker raised: Finding 12 needs a draft successor of PLAN-0002, and supersede is a human command: please run '! dist/bin/at-doc supersede PLAN-0002 --revision 4', then resolve this Blocker.
- 2026-12-10T10:06:57.401641000Z r9 human:tsbo blocker resolve lifecycle — blocker B1 resolved
- 2026-12-10T10:07:15.113903200Z r10 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-10T10:08:01.954677000Z agent:meta log lifecycle — Finding 12: PLAN-0003 supersedes PLAN-0002 with Group p5b (depends on p5), p6 depends on p5b, derives-from T-0119; revised, linted, submitted (review r3)
- 2026-12-10T10:08:09.421705400Z r11 agent:meta [in-progress → in-review] finish lifecycle — finished: P5b closed: findings 1-3 and 12 fixed (phase file names TICKET-0153 and T-0112, CONTEXT Pin, README doc/task/migrate rows, PLAN-0003 supersedes PLAN-0002 with Group p5b, in review: approve with dist/bin/at-doc approve PLAN-0003 --revision 3), every Decision line written, Status line, CLAUDE.md State and VISION say P5b done; the fog patch Impact handling (proposal I1-I7) on MAP-0001 can now be charted (0149 item 5), and TICKET-0148 stays a prerequisite of detailing P6 (T-0110); reviewer: check README's doc row against the doc contract's lint text and PLAN-0003's p5b scope outline; waiting for review
- 2026-12-10T10:19:40.187446500Z r12 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0117
