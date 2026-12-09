---
id: T-01M9D45AF65Q6FZT3GM8KM9YPR
handle: T-0116
type: task
title: Add at-migrate preflight-pins
status: done
revision: 8
created: 2026-12-09T10:04:08.057980800Z
updated: 2026-12-09T12:53:18.278934100Z
author: agent:meta
refs:
  - id: T-01M9D44TS439GX3Y8K9DC4MZWG
    rel: depends-on
    handle: T-0115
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
  - id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
    rel: input
    handle: TICKET-0129
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9D5ESK7P7CB4G7RJFS6STWT
    rel: input
    handle: TICKET-0152
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: detailed-by
    handle: TICKET-0151
    pins:
      preflight:
        revision: 3
group: p5b
role: coder
template: work-on-task
review: human
labels: []
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: legacy
    glob: roadmap/ticket/TICKET-0150-*.md
  - name: pin
    glob: roadmap/ticket/TICKET-0129-*.md
  - name: proposal
    glob: architecture/impact-handling/I0-reference-and-preflight-pinning.md
  - name: baseline
    glob: architecture/roadmap/reviews/phase-5b-baseline.md
  - name: stage
    glob: roadmap/ticket/TICKET-0152-*.md
outputs:
  - path: tools/migrate/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 4 of the phase file (input `phase`): the Tool `migrate` with the human command `at-migrate preflight-pins`, [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `decision`) items 13 to 16, as amended by [Migrating Tasks with a leftover stage](roadmap/ticket/TICKET-0152-migrating-tasks-with-a-leftover-stage.md) (input `stage`) and pinned down by [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`). The proposal I0 (input `proposal`, "Migration protocol") is input, not truth.

- A new module `tools/migrate` as `tools/CLAUDE.md` "Adding a Tool" says, with its own `openapi.yaml` and derived CLI, exposed as `at-migrate`; `preflight-pins` is a human command. It depends on the `task` module and writes every Task through `at-task`'s code (revision check, History), never through files of its own.
- The seam: `task` exposes one small public use case for the migration (e.g. `task.usecase.PinMigration`): reading the Tasks with their raw frontmatter and body, the new path's verdict per Task, resolving Handles, the Detail tickets naming a Task, and one write per Task (the given refs and `preflight-validation`, `preflight-pin` removed, the History operation `Operations.MIGRATE`, `TaskStatus.settle` applied, under the revision check). No hidden `at-task` operation. `migrate` holds the legacy reader, the old stale check, the mapping, the guard and the report.
- It takes over the old stale check that the last Task kept in `at-task` (`LegacyPreflightPins`, which leaves the `task` module) and reads the legacy field `preflight-pin` ([Detailing T-0071: the Preflight Pin](roadmap/ticket/TICKET-0129-detailing-t-0071-the-preflight-pin.md), input `pin`, says what it holds).
- The mapping of item 15, the conservative cases included; no Pin is ever raised to a current revision. The History line `migrate` of class `lifecycle`; `preflight-validation.revision` keeps the old value.
- The normalisation and the guard (input `stage`, items 1 to 3): the write applies `at-task`'s normalisation of a `stage` or `check-return` the status does not carry, listed per Task in the report; any other difference between the Task as it would be written and as stored, leaving out the migration's own fields, refuses that Task.
- A dry run by default, `--apply` writes. The report is Markdown and is also the command's response (`--format md` prints it). `--report <file>` is written before the first write with each Task's legacy block verbatim (the backup), each Task's verdict before and after, the normalisations, the conservative cases, the refused Tasks, the Tasks with a pending Quality check and the files with U+FFFD. `--apply` without `--report` is refused (exit 2), and so is `--apply` with a report file that already exists (exit 5); a dry run may overwrite it, and without `--report` only prints. Only an open Task with a Preflight gets a stale or valid verdict; any other Task shows "not checked (<status>)" on both sides, never a difference. A Task whose verdicts differ outside a documented conservative case is treated as a guard refusal: unwritten, listed as refused with both verdicts, the run goes on with the rest and exits 5 at the end, printing the report like `lint`'s; a dry run lists it the same way and exits 5 too. `--apply` re-checks every migrated Task and reindexes. Idempotent; an interrupted run is completed by running it again, without duplicate refs. The body and every field it does not own stay byte-identical, the normalisation excepted.
- Now `lint` reports a Task that still has `preflight-pin` as an error and `next` and `start` refuse it (exit 5), both naming `at-migrate preflight-pins` ([The legacy Preflight Pin while P5b is built](roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md), input `legacy`, item 1); the field stays in the schema.

Tests, end to end in scratch Workspaces: the old and new agreement on one legacy fixture (the phase file's 'Done when' item 2: the report's verdicts before and after agree outside the documented conservative cases), each conservative case, a Task with differing verdicts refused, dry run changes nothing, the report's content (a done Task "not checked"), `--apply` without `--report` and with an existing report file refused, an interrupted run completed, a repeated run changing nothing, byte-identical bodies and other fields (a file with U+FFFD among them), the normalisation of a leftover `stage` on a done Task, the guard refusing a Task with another difference (exit 5, the others written), a pending Quality check untouched, the `lint` error and the refusals. Check README's `at-migrate` row in `architecture/README.md` against the command.

## History

- 2026-12-09T10:04:08.009878200Z r1 agent:meta create content — created
- 2026-12-09T12:17:14.501944200Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-09T12:20:52.468699600Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-09T12:20:56.870854900Z agent:coder log lifecycle — Preflight Q1: TICKET-0152 becomes input stage; the description gains the normalisation and the guard, the tests both
- 2026-12-09T12:21:01.516805200Z agent:coder log lifecycle — Preflight Q2: task exposes one public use case for the migration (read, new verdict, resolve, Detail tickets, one write with Operations.MIGRATE under the revision check); LegacyPreflightPins moves out of task into migrate; no hidden at-task operation
- 2026-12-09T12:21:06.184111900Z agent:coder log lifecycle — Preflight Q3: the report is Markdown and the response; --apply requires --report (exit 2) and refuses an existing report file (exit 5); a dry run may overwrite it
- 2026-12-09T12:21:10.925800600Z agent:coder log lifecycle — Preflight Q4: a Task that is not open with a Preflight shows not checked (<status>) before and after, never a difference
- 2026-12-09T12:21:16.423358400Z agent:coder log lifecycle — Preflight Q5: differing verdicts outside a conservative case are treated as a guard refusal: unwritten, listed, exit 5 at the end, in dry run and --apply
- 2026-12-09T12:21:29.618902700Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: TICKET-0152 added as input; the migrate/task seam, the report's format and --report rules, unchecked Tasks and differing verdicts settled with the human; waiting for approval
- 2026-12-09T12:22:33.794173000Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T12:22:53.182981600Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-09T12:36:56.157555300Z agent:coder log lifecycle — tools/migrate with at-migrate preflight-pins (legacy check moved from task, mapping, guard, report); task: PinMigration seam, Operations.MIGRATE, lint error and next/start refusal; PreflightPinsCliTest (14 cases) and PreflightPinCliTest's legacy case green
- 2026-12-09T12:51:06.152949200Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Added tools/migrate with at-migrate preflight-pins (legacy check moved out of task, mapping with conservative cases, guard, Markdown report as backup, re-check, reindex) and the lint error and next/start refusal for preflight-pin; mvn verify green. Reviewer: migrate imports task's code through the new public PinMigration and TaskModule.pinMigration, the one exception to ADR 0008 (noted in tools/CLAUDE.md); the re-check compares stale/valid, not the text, since an own-change line names the raised revision; a write the store refuses (e.g. a legacy Pin above its target's revision) is found only by --apply, not the dry run; the guard compares field blocks as text, so a file that does not round-trip through the YAML codec is refused; waiting for review
- 2026-12-09T12:53:18.278934100Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0113
