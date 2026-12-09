---
id: T-01M8XRWBQKCWTREXCWBKR1SDB4
handle: T-0082
type: task
title: Keep status and Stage consistent through one value
status: done
revision: 10
created: 2026-12-03T10:58:23.628977000Z
updated: 2026-12-09T13:30:20.203850200Z
author: agent:meta
refs:
  - id: T-01M8S4EKW04379TP7A4231XE46
    rel: depends-on
    handle: T-0076
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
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
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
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
  - id: TICKET-01M8VFED6GV3QYFKPX4RN6T65F
    rel: input
    handle: TICKET-0127
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VHZ0DH385B7BBTTJ9BJKZP
    rel: input
    handle: TICKET-0128
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8VHZ0DH385B7BBTTJ9BJKZP
    rel: detailed-by
    handle: TICKET-0128
    pins:
      preflight:
        revision: 4
group: p3
role: coder
template: work-on-task
rework: 0
attempts: 0
blockers: []
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: decision
    glob: roadmap/ticket/TICKET-0132-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: preflight-rules
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: existing-tasks
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: detailing-draft
    glob: roadmap/ticket/TICKET-0127-*.md
  - name: detailing-preflight
    glob: roadmap/ticket/TICKET-0128-*.md
outputs:
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/TaskStatus.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/domain/TaskStatusTest.java
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/task.schema.json
preflight-validation:
  revision: 5
  policy: v1
---
Build [Task status and Stage as one value](roadmap/ticket/TICKET-0132-task-status-and-stage-as-one-value.md) (input `decision`, item 10 of the phase file): `status` and `stage` stay two frontmatter fields behind one value of the Task domain, their only writer. It amends 0033 items 3 and 9, 0120 item 7 and 0127 item 2 (inputs `stages`, `preflight-rules`, `detailing-draft`); the Preflight's default resolved on read (input `existing-tasks`) and the moves of T-0070 (input `detailing-preflight`) keep their behaviour. Read `tools/CLAUDE.md` before you start.

## Scope

1. **The value**: a record `TaskStatus(TaskState status, String stage)` in `task.domain`, exposed by `Entry`. `TaskStatus.of(fm)` reads the two fields under 0132 item 2: `draft` is the Preflight when `Preflight.has` holds, otherwise no Stage; `open` is Execute; `awaiting-approval`, `in-review`, `done`, `cancelled` have none; `in-progress` takes the stored `stage`, Execute without one. Named moves give the next value (`toDraft`, `start`, `back` to the entry status of the Stage, `approve`, the end of a Preflight, `finish`, `reopen`, `cancel`), and `write(fm)` sets `status` and adds `stage` only for `in-progress`, removing it otherwise. `Transitions.toDraft` and `Transitions.backToStage` go away; the callers in `Transitions`, `Redo`, `Planning` (create) and `Iteration` (Loop expansion, Instance Tasks) use the moves instead of `fm.put("status"|"stage", ...)`.
2. **One final pass**: the common `Lease` writes `status` on claim and release and stays untouched. Every frontmatter write of an existing Task ends by passing the frontmatter through `TaskStatus` in the same write. The pass sits in `TaskListContext.edited`, so it covers `change` and the direct writes of `Transitions.failedRun` and `raiseBlocker`; `Planning.raiseOnce` (a `group update` raising its members) passes through it too, through `edited` or by calling `TaskStatus` itself. Creation (`Planning`, `Iteration`) writes through the moves of item 1, and `log` (an `amend` of the History body only) is no write that repairs. The pass corrects what the Lease wrote (a released Preflight Run goes back to `draft`), and repairs a file off the rule on its next write (0132 item 3), with the revision check as before. Sets, Loops and Groups keep their own status code and never get a `stage`. Reads, index refreshes, `lint`, `log` and the read model leave the files alone.
3. **Readers**: `show`, JSON, field selection, Filter Expressions, Print Templates and `task.stage` in the Prompt data carry the derived Stage under the name `stage`, absent where there is none (0132 item 4). `render --stage` and the automatic choice of the Prompt (`ReadModel`, stale Pin included) read the same value. `TaskHistory` is unchanged (0132 item 5).
4. **`lint`**: a stored `stage` where the status implies one, or a missing `stage` on `in-progress`, is a warning, not an error, so `at-task lint` still exits 0 on this repository (T-0073, T-0074, T-0079).
5. **Display**: `list --format md` builds the column `status/state` through one function: it appends the Stage of the Task's current or next Run when it is not Execute, that is the derived Stage plus `· preflight` for an `open` Task with a Preflight whose Pin is stale or missing (one Pin check per such row). 0132 item 6 also names `find --format md`; no `find` lists Tasks yet (at-task has none, `at-doc find` lists no Tasks), so `list` is the function's only caller, and a later `find` uses the same one. The column `stages` stays. `list --help` says so.
6. **Contract texts**: every text in `openapi.yaml` (operations, summaries, help) and the `stage` description in `types/task.schema.json` describe the rule instead of "open with stage execute" or "absent means execute", among them create, update, start, `preflight`, `refine`, the end of a Preflight, `approve`, `redo --to`, `next`, `group update` and `list`. "A draft with stage preflight" may stay where it reads as the derived value; no text says or implies that `open` or `done` store a `stage`.

## Tests

- `TaskStatusTest`: every status with a stored, a missing and a wrong `stage`; a draft with and without a Preflight; each move and what `write` leaves in the frontmatter.
- Use case, with legacy fixtures (`done` with `stage: execute`, a draft without a Preflight with `stage: preflight`, `in-progress` without `stage`): reading them leaves the file unchanged; the next write removes or adds the key; `log` leaves it; `lint` warns.
- A Preflight start, abort, expired Lease, end with and without approval, and `approve` leave `stage` only on `in-progress`; a released Preflight Run returns to `draft`, an Execute Run to `open`, neither counting an attempt.
- A failed Run returns the Task to `open` without `stage`, a Blocker raised during a running Preflight to `draft` without it; a `group update` on a legacy `open` member with `stage: execute` removes the key in the same write.
- `show` and JSON carry no `stage` on a `done` Task; `--filter 'stage = preflight'` matches drafts with a Preflight and running Preflights.
- `list` shows `· preflight` on an `open` Task with a stale or missing Pin, and none on a `done` one.
- `mvn verify` is green.

## History

- 2026-12-03T10:58:23.565475400Z r1 agent:meta create content — created
- 2026-12-03T11:01:23.619598600Z r2 agent:meta update content {review, template, inputs, outputs, description} — updated
- 2026-12-03T13:29:17.883882700Z r3 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-03T13:34:23.527033000Z r4 agent:coder refine content {description} — refined
- 2026-12-03T13:34:34.008899300Z agent:coder log lifecycle — Preflight: item 5 names list only; no find lists Tasks yet, a later find uses the same function (human)
- 2026-12-03T13:34:37.660695800Z agent:coder log lifecycle — Preflight: the final pass sits in TaskListContext.edited, covering change, failedRun and raiseBlocker; Planning.raiseOnce passes through it too; creation uses the moves; log does not repair; tests added (human)
- 2026-12-03T13:34:41.242085100Z agent:coder log lifecycle — Preflight: item 6 covers every text in openapi.yaml and the stage description in task.schema.json, not a list of six operations (human)
- 2026-12-03T13:34:47.394856800Z r5 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight found three gaps (find names no command for Tasks, Task writes outside change, contract texts beyond the six listed) and refined items 2, 5, 6 and the tests as the human settled them.; waiting for approval
- 2026-12-03T13:35:25.795345400Z r6 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-03T13:35:40.422160500Z r7 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-03T13:48:51.096220400Z agent:coder log lifecycle — TaskStatus value with moves and the final pass in TaskListContext.edited; all writers moved over; readers, list display, lint warning, contract texts and schema done; tests added; running mvn verify
- 2026-12-03T13:52:57.329567900Z r8 agent:coder [in-progress → in-review] finish lifecycle — finished: TaskStatus (domain) is the only writer of status and stage, with named moves and a final pass TaskStatus.settle in TaskListContext.edited and Planning.raiseOnce; readers (show, JSON, filters, Print Templates, Prompt choice) use the derived Stage, list md appends a due Preflight on open Tasks, lint warns about off-rule files (7 on this repo, exit 0), contract and schema texts follow the rule; mvn verify green. Review beyond the outputs: the settle rule telling a Lease release from the end of a Preflight by the stored preflight stage, TaskListContext.put for mixed Task/Set/Loop writes, the new TaskStatus.done() for Update Tasks, the updated expectations in DraftsCliTest/TaskCliTest/PreflightCliTest (open now shows stage execute, a draft without a Preflight none), TaskStatusCliTest, and tools/CLAUDE.md.; waiting for review
- 2026-12-03T13:54:05.686308800Z r9 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0078
- 2026-12-09T13:30:20.203850200Z r10 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
