---
id: T-01M8XRWBQKCWTREXCWBKR1SDB4
handle: T-0082
type: task
title: Keep status and Stage consistent through one value
status: draft
revision: 2
created: 2026-12-03T10:58:23.628977000Z
updated: 2026-12-03T11:01:23.619598600Z
author: agent:meta
refs:
  - id: T-01M8S4EKW04379TP7A4231XE46
    rel: depends-on
    handle: T-0076
group: p3
role: coder
template: work-on-task
stage: preflight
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
---
Build [Task status and Stage as one value](roadmap/ticket/TICKET-0132-task-status-and-stage-as-one-value.md) (input `decision`, item 10 of the phase file): `status` and `stage` stay two frontmatter fields behind one value of the Task domain, their only writer. It amends 0033 items 3 and 9, 0120 item 7 and 0127 item 2 (inputs `stages`, `preflight-rules`, `detailing-draft`); the Preflight's default resolved on read (input `existing-tasks`) and the moves of T-0070 (input `detailing-preflight`) keep their behaviour. Read `tools/CLAUDE.md` before you start.

## Scope

1. **The value**: a record `TaskStatus(TaskState status, String stage)` in `task.domain`, exposed by `Entry`. `TaskStatus.of(fm)` reads the two fields under 0132 item 2: `draft` is the Preflight when `Preflight.has` holds, otherwise no Stage; `open` is Execute; `awaiting-approval`, `in-review`, `done`, `cancelled` have none; `in-progress` takes the stored `stage`, Execute without one. Named moves give the next value (`toDraft`, `start`, `back` to the entry status of the Stage, `approve`, the end of a Preflight, `finish`, `reopen`, `cancel`), and `write(fm)` sets `status` and adds `stage` only for `in-progress`, removing it otherwise. `Transitions.toDraft` and `Transitions.backToStage` go away; the callers in `Transitions`, `Redo`, `Planning` (create) and `Iteration` (Loop expansion, Instance Tasks) use the moves instead of `fm.put("status"|"stage", ...)`.
2. **One final pass**: the common `Lease` writes `status` on claim and release and stays untouched. Every write of a Task in `TaskListContext.change` ends by passing the frontmatter through `TaskStatus` in the same write. That pass corrects what the Lease wrote (a released Preflight Run goes back to `draft`), and repairs a file off the rule on its next write (0132 item 3), with the revision check as before. Sets, Loops and Groups keep their own status code and never get a `stage`. Reads, index refreshes, `lint` and the read model leave the files alone.
3. **Readers**: `show`, JSON, field selection, Filter Expressions, Print Templates and `task.stage` in the Prompt data carry the derived Stage under the name `stage`, absent where there is none (0132 item 4). `render --stage` and the automatic choice of the Prompt (`ReadModel`, stale Pin included) read the same value. `TaskHistory` is unchanged (0132 item 5).
4. **`lint`**: a stored `stage` where the status implies one, or a missing `stage` on `in-progress`, is a warning, not an error, so `at-task lint` still exits 0 on this repository (T-0073, T-0074, T-0079).
5. **Display**: `list` and `find --format md` share one function for the column `status/state`: it appends the Stage of the Task's current or next Run when it is not Execute, that is the derived Stage plus `· preflight` for an `open` Task with a Preflight whose Pin is stale or missing (one Pin check per such row). The column `stages` stays. `list --help` says so.
6. **Contract texts**: `openapi.yaml` (create, update, the end of a Preflight, `approve`, `redo --to`, `list`) and the `stage` description in `types/task.schema.json` describe the rule instead of "open with stage execute" or "absent means execute".

## Tests

- `TaskStatusTest`: every status with a stored, a missing and a wrong `stage`; a draft with and without a Preflight; each move and what `write` leaves in the frontmatter.
- Use case, with legacy fixtures (`done` with `stage: execute`, a draft without a Preflight with `stage: preflight`, `in-progress` without `stage`): reading them leaves the file unchanged; the next write removes or adds the key; `lint` warns.
- A Preflight start, abort, expired Lease, end with and without approval, and `approve` leave `stage` only on `in-progress`; a released Preflight Run returns to `draft`, an Execute Run to `open`, neither counting an attempt.
- `show` and JSON carry no `stage` on a `done` Task; `--filter 'stage = preflight'` matches drafts with a Preflight and running Preflights.
- `list` shows `· preflight` on an `open` Task with a stale or missing Pin, and none on a `done` one.
- `mvn verify` is green.

## History

- 2026-12-03T10:58:23.565475400Z r1 agent:meta create content — created
- 2026-12-03T11:01:23.619598600Z r2 agent:meta update content {review, template, inputs, outputs, description} — updated
