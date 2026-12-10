---
id: T-01M9D45QFAV1M0FHKZFE62NH61
handle: T-0118
type: task
title: P5b review
status: done
revision: 8
created: 2026-12-09T10:04:21.372970100Z
updated: 2026-12-10T08:05:19.257516200Z
author: agent:meta
refs:
  - id: T-01M9D45GW57KJ52PKCJ2NJAJJ1
    rel: depends-on
    handle: T-0117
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
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D419A2X2DXR1RZ3E3ECY9J
    rel: input
    handle: TICKET-0150
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D5ESK7P7CB4G7RJFS6STWT
    rel: input
    handle: TICKET-0152
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D9808ZCFKPS68WB822EKAH
    rel: input
    handle: TICKET-0153
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: input
    handle: TICKET-0083
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYGVGQT4F46VZQ31W3N
    rel: input
    handle: TICKET-0085
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
    rel: input
    handle: TICKET-0122
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
    rel: input
    handle: TICKET-0129
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8XX5TRRK1G0XNH8A7847R5S
    rel: input
    handle: TICKET-0134
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: input
    handle: TICKET-0137
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: input
    handle: MAP-0001
    via:
      - glob
    pins:
      preflight:
        revision: 6
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: detailed-by
    handle: TICKET-0151
    pins:
      preflight:
        revision: 3
group: p5b
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: method
    glob: roadmap/ticket/TICKET-{0070,0073}-*.md
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-{0149,0150,0152,0153}-*.md
  - name: decisions
    glob: roadmap/ticket/TICKET-{0083,0085,0120,0122,0129,0132,0134,0137}-*.md
  - name: proposal
    glob: architecture/impact-handling/I0-reference-and-preflight-pinning.md
  - name: baseline
    glob: architecture/roadmap/reviews/phase-5b-baseline.md
  - name: migration
    glob: architecture/roadmap/reviews/phase-5b-migration-report.md
  - name: readme
    glob: architecture/README.md
  - name: context
    glob: CONTEXT.md
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md,architecture/CLAUDE.md}'
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: example
    glob: architecture/roadmap/reviews/phase-5-review.md
outputs:
  - path: architecture/roadmap/reviews/phase-5b-review.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Review P5b as [Reviewing a phase](roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides (input `method`): check every 'Done when' item of the phase file (input `phase`) with evidence (tests or a scratch-Workspace transcript) and the drift between the P5b Tasks and the docs: the phase file against its Detail and decision tickets (inputs `detailing`, `decision`, `decisions`; the phase file not naming [No ordinary Pin on a Materialized Reference](roadmap/ticket/TICKET-0153-no-ordinary-pin-on-a-materialized-refere.md) is a Drift row with a finding of its own), README's Tools table, `CONTEXT.md` and the `CLAUDE.md` files against the code (inputs `readme`, `context`, `claude`), and every open ticket on the Map (input `map`) assigned to a later phase. For item 8, record the implementation baseline (input `baseline`), the test results before and after, the migration report (input `migration`, checked against [Migrating Tasks with a leftover stage](roadmap/ticket/TICKET-0152-migrating-tasks-with-a-leftover-stage.md) and the normalisation of [Task status and Stage as one value](roadmap/ticket/TICKET-0132-task-status-and-stage-as-one-value.md) item 3), the compatibility limits and the remaining gaps: the finish-time observation race, the Run provenance of `at-doc` writes ([A Run on at-doc writes](roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md), open, stays in P6) and the U+FFFD the migration lists but does not repair ([Replacement characters from another clone](roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md), open; check that a later phase takes it). The proposal I0 (input `proposal`) is input, not truth: where the review departs from its acceptance criteria, say why. The review covers every Task of Group p5b, including Tasks added after the Detailing. Write `architecture/roadmap/reviews/phase-5b-review.md` with one proposed outcome per finding (fix in P5b, defer, accept), in the form of the P5 review (input `example`). Change nothing else; create no Tasks.

## History

- 2026-12-09T10:04:21.318362800Z r1 agent:meta create content — created
- 2026-12-09T13:51:04.254221600Z r2 agent:reviewer [draft → in-progress] start lifecycle — started
- 2026-12-09T14:56:11.540968500Z r3 agent:reviewer refine content {description, inputs} — refined
- 2026-12-09T14:56:17.287918900Z agent:reviewer log lifecycle — Preflight Q1: input decision widened to TICKET-0149, -0150, -0152 and -0153; the phase file not naming 0153 is a Drift row for the review
- 2026-12-09T14:56:23.227391700Z agent:reviewer log lifecycle — Preflight Q2: TICKET-0132 added to input decisions, to check the migration report's normalisation (item 3)
- 2026-12-09T14:56:29.294131500Z agent:reviewer log lifecycle — Preflight Q3: the description names the open TICKET-0148 beside TICKET-0141 as a remaining gap, by link, not as an input
- 2026-12-09T14:56:35.378401600Z agent:reviewer log lifecycle — Preflight Q4: branch p5b/phase-review, since p5b/review is checked out in another worktree
- 2026-12-09T14:56:49.780547900Z r4 agent:reviewer [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight added TICKET-0152, -0153 and -0132 as inputs and named the open TICKET-0148 as a remaining gap in the description; branch p5b/phase-review.; waiting for approval
- 2026-12-09T14:59:04.910742000Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T14:59:26.204804600Z r6 agent:reviewer [open → in-progress] start lifecycle — started
- 2026-12-09T15:07:44.347137500Z agent:reviewer log lifecycle — mvn verify green at 174740e: exit 0, 349 suites, 1763 tests, 0 failing (baseline 1698); lints clean; scratch checks of a hand-removed input ref, reindex, refine and create done
- 2026-12-09T15:10:11.349428800Z agent:reviewer log lifecycle — Wrote architecture/roadmap/reviews/phase-5b-review.md: items 1-4, 6, 7 met, 5 and 8 partly; 8 Drift rows; 13 findings (7 fix in P5b: 1-3 and 12 in T-0119, 4-6 in one fix Task; 6 accept)
- 2026-12-09T15:10:19.607833400Z r7 agent:reviewer [in-progress → in-review] finish lifecycle — finished: P5b review written: 6 of 8 Done-when items met, 5 and 8 partly (README doc row, CONTEXT Pin, schema and contract texts lag), 13 findings; reviewer: check finding 12 (PLAN-0002 lacks Group p5b) and finding 5 (test gaps, refine's dropped assertion), the scratch checks of a hand-removed input ref and reindex, and that skills/check.sh needs TMPDIR outside the repo; waiting for review
- 2026-12-10T08:05:19.256516000Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0115
