---
id: T-01M9D2PW0FDXRCB5A0075CZJBX
handle: T-0112
type: task
title: Detail P5b
status: done
revision: 9
created: 2026-12-09T09:38:45.925402900Z
updated: 2026-12-09T13:30:20.852218700Z
author: agent:meta
refs:
  - id: T-01M96HB29Q1YN5GFGRHFXPMH88
    rel: depends-on
    handle: T-0109
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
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
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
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
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: input
    handle: TICKET-0070
    via:
      - glob
    pins:
      preflight:
        revision: 1
group: p5b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: proposal
    glob: architecture/impact-handling/I0-reference-and-preflight-pinning.md
  - name: detail-p5
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: waits
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: pin
    glob: roadmap/ticket/TICKET-0129-*.md
  - name: detail-precondition
    glob: roadmap/ticket/TICKET-0134-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: pinning
    glob: roadmap/ticket/TICKET-0083-*.md
  - name: pins-common
    glob: roadmap/ticket/TICKET-0085-*.md
  - name: review
    glob: roadmap/ticket/TICKET-0070-*.md
outputs:
  - path: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Derive the next Task List, as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 1 (input `uninterrupted`) puts it at the end of the list: give Group `p5b` its Tasks from the phase file of P5b (input `phase`, its 'To add detail') and [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `decision`), with Deliverables and a refined 'Done when' in the phase file, and record the Detailing as the Detail step of `CLAUDE.md` says (one Detail ticket naming every new Task, a decision ticket where a decision changes). It builds on the decisions 0149 amends (inputs `waits`, `pin`, `detail-precondition`, `own-writes`, `pinning`), on the Pins in `common` (input `pins-common`) and on how a phase is reviewed and closed (input `review`). The proposal I0 (input `proposal`) is input, not truth; [Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detail-p5`) shows how the Tasks of the last phase were cut.

The session: the Tasks are derived in one grilling session with the human, as Detail P5 (T-0099) was: call the Skill tool with `agent-tools-core:grilling` (not another plugin's grilling), right after this Task's Preflight, recording each round with `at-task log`.

Scope of the session, besides cutting and ordering the Tasks:

- **The cut** 'To add detail' proposes: schema and `common`, `at-task`'s Pin on the new model, `at-migrate`, running the migration on this Workspace, the review and the closing; whether a cut Task is too large.
- **The baseline**: whether the recheck of I0's baseline against `main` and the reproducible pre-change test run are a Task of their own or the first step of the first code Task, and where its record lives.
- **Running the migration**: `at-migrate preflight-pins` is a human command; who runs the dry run and `--apply` on this Workspace, and how the report is kept.
- **Porting the tests**: how `PreflightPinCliTest` and `TicketWaitsCliTest` are ported to equivalent assertions, and which Task does it.
- **The docs**: which Tasks bring `CONTEXT.md`, README's Tools table and the contracts up to date.

The last Tasks of `p5b` are its review, its closing and 'Detail P6' (T-0110, moved into `p5b`): T-0110 then depends on the closing of P5b instead of this Task. Open tickets (TICKET-0141, TICKET-0148) are never named by input glob, which would make a Task wait on them. The new Tasks and tickets have no Handles yet: the finish summary names them.

## History

- 2026-12-09T09:38:45.865803400Z r1 agent:meta create content — created
- 2026-12-09T09:39:35.590115500Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-09T09:42:20.202337600Z r3 agent:meta refine content {inputs, description} — refined
- 2026-12-09T09:42:38.122293000Z agent:meta log lifecycle — Preflight Q1 T-0110 [Task]: stays in p5b, the Execute Run makes it depend on the closing of P5b
- 2026-12-09T09:42:50.120648000Z agent:meta log lifecycle — Preflight Q2 inputs [Task]: added 0120 (waits), 0129 (pin), 0134 (detail-precondition), 0137 (own-writes), 0083 (pinning), 0085 (pins-common), 0070 (review) by glob; 0122 not, only its item 4 changes
- 2026-12-09T09:43:02.355123300Z agent:meta log lifecycle — Preflight Q3 scope [Task]: the description names the session's scope (the cut, the baseline, running the migration, porting the tests, the docs) without deciding it
- 2026-12-09T09:43:26.540314600Z r4 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight kept T-0110 in p5b, added the tickets 0149 amends plus 0085 and 0070 as inputs and named the session's scope (cut, baseline, running the migration, porting the tests, docs); waiting for approval
- 2026-12-09T09:47:51.786727700Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T09:49:31.310542200Z r6 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-09T09:58:20.419010800Z agent:meta log lifecycle — Round 1: Q1 cut [detail] — 1 baseline, 2 schema and common, 3 at-task's Pin on the new model, 4 at-migrate preflight-pins, 5 run the migration, 6 review, 7 close, 8 Detail P6 (T-0110), each on the one before; Q2 baseline [detail] — own no-code reviewer Task, record reviews/phase-5b-baseline.md; Q3 legacy field [detail] — Task 3 stops reading preflight-pin (no Validation Record, so a new Preflight) and keeps the old check as a class, Task 4 moves it into tools/migrate with the lint error and the next/start refusal; preflight-pin stays in the schema as legacy until at-migrate is dropped; Q4 tests [detail] — Task 3 ports both tests and adds the missing Done-when 3 cases, Task 4 the old/new agreement test; Q5 running [detail] — Task 5 meta, the human runs dry run and --apply, report reviews/phase-5b-migration-report.md committed, then lint and next; Q6 docs [detail] — each code Task its contract, Task 3 tools/CLAUDE.md, Task 4 checks README's at-migrate row, the review checks item 8
- 2026-12-09T09:59:35.234429100Z agent:meta log lifecycle — Round 2: Q1 inputs [detail] — all Tasks the P5b Detail ticket and 0149; baseline I0; schema/common 0083, 0085; at-task 0120, 0129, 0134, 0137; at-migrate 0129, I0; review 0070, phase file, I0, baseline file; close 0070, 0073; T-0110 unchanged, depends on Close P5b; 0141 and 0148 in text only; Q2 roles [detail] — coder 2-4, reviewer baseline and review, meta run and close, review human, no-code labels, branches p5b/<short-name>; Q3 schema timing [decision] — one grilling ticket amending 0149 item 14: preflight-pin stays in the schema as legacy read only by at-migrate, lint error, removed with at-migrate; between Tasks 3 and 4 it counts as no Pin; Q4 phase file [Task] — one Deliverable per Task 1-5, Done when plus the baseline and report files and the legacy field, To add detail replaced by a pointer to the Detail ticket
- 2026-12-09T10:01:49.633170900Z agent:meta log lifecycle — Closing: the human confirmed the shared understanding after two rounds; Parked: none
- 2026-12-09T10:05:44.464608700Z agent:meta log lifecycle — Recorded: decision ticket TICKET-0150 (amends 0149 item 14), Tasks T-0113 to T-0119 in Group p5b (G-0007), T-0110 now depends on T-0119, Detail ticket TICKET-0151, Deliverables and Done when in the phase file
- 2026-12-09T10:06:10.521164700Z r7 agent:meta [in-progress → in-review] finish lifecycle — finished: Detailed P5b in two rounds: Group p5b (G-0007) with T-0113 to T-0119 (baseline, Pins in refs in schema and common, at-task's Pin in refs, at-migrate preflight-pins, migrating this Workspace, review, close), T-0110 moved into p5b behind T-0119, Detail ticket TICKET-0151, decision ticket TICKET-0150 (amends 0149 item 14: preflight-pin stays a legacy schema field until at-migrate is dropped, ignored by at-task before at-migrate exists), Deliverables and Done when in the phase file; a reviewer should look at TICKET-0150 and at TICKET-0151 also naming T-0112 and T-0110 in its tasks.; waiting for review
- 2026-12-09T10:09:50.569616000Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0109
- 2026-12-09T13:30:20.852218700Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
