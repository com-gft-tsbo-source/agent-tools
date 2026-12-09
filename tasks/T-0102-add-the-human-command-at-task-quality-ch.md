---
id: T-01M96HADV336YMR3CB0XZDKDS0
handle: T-0102
type: task
title: Add the human command at-task quality-check
status: done
revision: 9
created: 2026-12-06T20:39:25.799124091Z
updated: 2026-12-09T13:30:20.643650700Z
author: agent:meta
refs:
  - id: T-01M96HAATK0GBSCF7MQB73AY4T
    rel: depends-on
    handle: T-0101
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: input
    handle: TICKET-0033
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S45QKDXVXCCJXP4VT5YXMB
    rel: input
    handle: TICKET-0121
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: input
    handle: TICKET-0019
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M96J643WQBANTT8QCCA2E343
    rel: input
    handle: TICKET-0144
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96KSBZZV8090M47J2BXSMGM
    rel: input
    handle: TICKET-0145
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: detailed-by
    handle: TICKET-0143
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96J643WQBANTT8QCCA2E343
    rel: detailed-by
    handle: TICKET-0144
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96KSBZZV8090M47J2BXSMGM
    rel: detailed-by
    handle: TICKET-0145
    pins:
      preflight:
        revision: 3
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
  - name: preflight-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: findings
    glob: roadmap/ticket/TICKET-0019-*.md
  - name: detailing-block
    glob: roadmap/ticket/TICKET-0144-*.md
  - name: detailing-stage
    glob: roadmap/ticket/TICKET-0145-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 3 of the phase file (input `phase`): the human command `at-task quality-check <task> --revision n [--reason]` of [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 7 (input `stages`), as [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) item 4 decides. Builds on the Quality-check block (T-0100, input `detailing-block`) and Stage (T-0101, input `detailing-stage`). Only a human runs it (an Agent is refused, exit 5), and only for a Task with a Quality-check block. Not an Agent Command.

- **`open`**: only when the last Execute `finish` succeeded and nothing came since (no rework, no Failed Run); it sets `stage: quality-check`, and the check runs as T-0101's Stage. An `open` Task never finished, one waiting for a rework Execute and one whose Quality check is already due are exit 5.
- **`in-review` and `done`**: it keeps the status and stores `stage: quality-check`, so dependants do not wait again; `next` hands the Task out, and `start` moves it to `in-progress · quality-check`, storing the status it came from in `check-return`, written only through the one value (`TaskStatus`). Notes return the Task to `check-return`, documented by the Finding; errors send it to `open` (Execute; `draft` under a Preflight with `always: true`) with `rework` + 1 and the Finding as input `quality-check`, as T-0101's Stage does. Errors reopen only the Task itself: dependants still open wait through `depends-on`, done ones stay done.
- **A manual check's Run that ends without `finish`** (release, expired Lease, Blocker, Failed Run) goes back to `check-return` with `stage: quality-check`, pending again; `check-return` is removed. A Failed Run raises `attempts` as usual.
- **While a manual check is pending or running**, `review submit`, `review request`, `preflight` and a second `quality-check` are refused (exit 5: a Quality check is pending, let it run first); `redo` and `cancel` go ahead with their own value, dropping `stage` and `check-return` (a running check is released first, as today); `update` is unchanged.
- **Any other state** is exit 5.
- **Display and lint**: `list` and `find` show `in-review · quality-check`, `done · quality-check` and `in-progress · quality-check`; `show` and JSON carry `check-return`; `types/task.schema.json` declares `check-return` (`in-review | done`). `lint` warns about `check-return` outside `in-progress · quality-check` and about a `check-return` with `stage: quality-check` on `in-review` or `done`; the next write repairs both. History: `quality check requested[: <reason>]` for the command, `started the Quality check` for the start, `finished the Quality check: …; back to <check-return>` on the return with notes.

Tests: the command on `open`, `in-review` and `done`, with notes and with errors; the dependants of a `done` Task staying ready during the check and done ones staying done after errors; a released manual check returning to its entry; the refusals (Agent, no block, wrong states, the commands refused while a check is pending); `check-return` absent after the return; `lint` on a file off the rule. Update `CONTEXT.md`, README's Tools table, tools/CLAUDE.md and the contract for what it builds.

## History

- 2026-12-06T20:39:25.752371417Z r1 agent:meta create content — created
- 2026-12-06T21:47:07.316123955Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-06T21:48:46.651687245Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-06T21:48:55.427491930Z agent:coder log lifecycle — Preflight: TICKET-0144 and TICKET-0145 (Detail tickets naming T-0102) added as inputs detailing-block and detailing-stage
- 2026-12-06T21:48:59.514153216Z agent:coder log lifecycle — Preflight decision: on open only after a successful last Execute finish with nothing since; never-finished, rework and already-due are exit 5
- 2026-12-06T21:49:03.527321223Z agent:coder log lifecycle — Preflight decision: while a manual check is pending or running, review submit, review request, preflight and quality-check are refused; redo and cancel go ahead dropping stage and check-return; update unchanged
- 2026-12-06T21:49:07.419268181Z agent:coder log lifecycle — Preflight decision: a manual check's Run ending without finish returns to check-return with stage quality-check; errors reopen only the Task, done dependants stay done
- 2026-12-06T21:49:11.464299433Z agent:coder log lifecycle — Preflight decision: display in-review/done/in-progress �� quality-check, check-return in show, JSON and the schema, lint warnings off the rule, History messages as in the description
- 2026-12-06T21:49:18.191904811Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight added TICKET-0144 and TICKET-0145 as inputs and pinned the open states the command takes, the commands refused during a manual check, the release return, the dependants on errors and display/lint in the description.; waiting for approval
- 2026-12-06T21:49:48.558207946Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-06T21:50:01.813932280Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-06T21:56:47.237312937Z agent:coder log lifecycle — TaskStatus: check-return, requestQualityCheck, start/back/passQualityCheck for a manual check, settle and lint rule; Entry.readyStatus takes a pending manual check, PlannedOrder.isDone a running one on a done Task; Transitions.requestQualityCheck and the refusals; contract, schema; tests ManualQualityCheckCliTest, TaskStatusTest
- 2026-12-06T22:01:51.782167715Z agent:coder log lifecycle — CONTEXT.md (Quality check), README Tools table, tools/CLAUDE.md updated; mvn verify green; md output of quality-check, list and --help checked
- 2026-12-06T22:01:55.804850103Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Built the human command at-task quality-check (open after a successful Execute, in-review/done kept with stage quality-check, check-return while it runs, notes back there, errors as rework, a release back to the pending check); a reviewer should look at PlannedOrder.isDone counting a running check of a done Task as done so dependants stay ready during the Run too, the open case read from History (TaskHistory.lastChangeFinished), the refusals placed in review request/submit and preflight, and the changed StoredStages expectations (done with stage quality-check is now on the rule).; waiting for review
- 2026-12-06T22:02:52.441533784Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0100
- 2026-12-09T13:30:20.643650700Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
