---
id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
handle: TICKET-0132
type: ticket
title: Task status and Stage as one value
status: resolved
revision: 3
created: 2026-12-03T10:43:24.281135400Z
updated: 2026-12-03T10:55:45.116858200Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: amends
    handle: TICKET-0033
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
  - id: TICKET-01M8VFED6GV3QYFKPX4RN6T65F
    rel: amends
    handle: TICKET-0127
kind: grilling
gist: status and stage stay two fields behind one Task-domain value, their only writer;
  the Stage is implied by the status (draft Preflight if the Task has one, open Execute,
  none after) and stored only where the status leaves it open (in-progress in P3);
  off-rule files read the derived value, lint reports, the next write repairs; list
  shows the Stage of the current or next Run, a due Preflight on open included.
resolved: 2026-12-03T10:55:45.106802900Z
---
# Task status and Stage as one value

## Question

Status and stage are two independent frontmatter fields, written at many places, so a file can hold combinations that make no sense (draft with stage execute, done with stage execute, open with stage preflight repaired by backToStage). How are the two fields kept consistent without merging them: where is stage stored, who writes both, how are off-table combinations read, and what do filters, History and the list display show?

## Resolution

Grilled with the human on 2026-12-03 after evaluating a brief that would merge `status` and `stage` into one field; the human kept the two fields. Amends [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) items 3 and 9, [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 7 and [Detailing T-0069: the draft model](TICKET-0127-detailing-t-0069-the-draft-model.md) item 2. [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) item 8 (`awaiting-human` keeps its Stage) already fits the rule below and is not amended. No new term, no ADR. Built in P3, before the Detailing of P3b.

1. **Two fields, one value**: `status` and `stage` stay two frontmatter fields. One value of the Task domain (`TaskStatus` in the code) reads them together and is their only writer: create, Loop expansion, every transition, `redo`, `approve`, the end of a Preflight and the moves of the Preflight Pin change them only through it. No other code writes either field.
2. **The Stage is implied by the status**, and stored only where the status leaves it open: `draft` is the Preflight when the Task has one (decided when the Task is read, as 0121 item 1 decides the default), otherwise no Stage; `open` is Execute; `awaiting-approval`, `in-review`, `done` and `cancelled` have no Stage. In P3 only `in-progress` stores `stage`; without it, it is Execute, as today.
3. **Files that do not fit the rule**: a read takes the status as given and the Stage as item 2 derives it, ignoring a stored `stage` where the status implies one. `lint` reports a leftover or missing `stage`; the next normal write of the Task removes or adds it in the same write. No migration: existing Tasks, `done` ones with `stage: execute` included, are corrected when they are next written.
4. **One meaning of `stage`**: `show`, JSON, field selection, Filter Expressions, Print Templates and `task.stage` in the Prompt data carry the derived Stage under the existing name, absent where there is none. No new Virtual Field. `at-template render --stage` and the automatic choice of the Prompt stay as they are and read the same value.
5. **History is unchanged in P3**: neither the line format nor old lines change. A start from `draft` is a Preflight start, a start from `open` an Execute start. Known limit: the Quality check makes a start from `open` ambiguous; P3b settles it when it builds the Quality check.
6. **Display** in `list` and `find --format md`: the column `status/state` appends the Stage of the Task's current or next Run when it is not Execute (0033 item 9's form), including `· preflight` for an `open` Task whose Preflight Pin is stale or missing, as `next`, `start` and `render --task` treat it. The Pin needs the Workspace, so the display checks it, not the value of item 1. The column `stages` stays.
7. **P3b extends the rule**: its Detailing adds `awaiting-human` and the Quality check, a manual check's return included, to the same value under the rule of item 2: a stored Stage only where the status leaves it open.

## History

- 2026-12-03T10:43:24.212539100Z r1 agent:meta ticket create content — created
- 2026-12-03T10:43:31.479097800Z agent:meta log lifecycle — Round 1: Q1 Create the ticket now — yes, rounds logged here, amends refs at resolve; Q2 Where stage is stored — implied by status (draft=Preflight, open=Execute, none for awaiting-approval/in-review/done/cancelled), stored only where the status leaves it open, in P3 in-progress; Q3 One writer — every status/stage change goes through the Task-domain TaskStatus value, stated as a rule; Q4 Scope — P3 only, P3b Detailing extends the same rule for awaiting-human and the Quality check; taken in: the display of list/find --format md
- 2026-12-03T10:45:58.669485500Z agent:meta log lifecycle — Round 2: Q1 Off-table combinations — read tolerates and shows the effective value (status wins, in-progress without stage is Execute), lint reports, the next write repairs, no migration; Q2 Draft without a Preflight — Stage Preflight when the Task has one, else none, resolved on read; Q3 stage in output, filters, Print Templates and Prompt data — the effective Stage under the existing name, no new field, render --stage unchanged; Q4 History — unchanged in P3, the start Stage inferred from the from-status, limit named for P3b's Quality check; Q5 Display — the Stage of the current or next Run, appended when not Execute, including a due Preflight on an open Task (stale or missing Pin, checked in the display code), stages column unchanged
- 2026-12-03T10:53:00.882655000Z agent:meta log lifecycle — Round 3: Q1 Amends — TICKET-0033 items 3 and 9, TICKET-0120 item 7, TICKET-0127 item 2; 0080 item 8 fits the rule and is not amended; Q2 Where built — P3, before P3b's Detailing, as a Task in Group p3 before T-0077 (created by the human or a separate step); phase-3-preflight-and-waits.md gets one line at resolve; Q3 Terms — no CONTEXT.md change, no ADR
- 2026-12-03T10:55:32.251918000Z agent:meta log lifecycle — Closing: the human confirmed the shared understanding: two fields behind one TaskStatus value as their only writer; Stage implied by status, stored only for in-progress in P3; off-rule files read derived, lint reports, next write repairs; stage everywhere the derived one; History unchanged with the Quality-check limit for P3b; list shows the Stage of the current or next Run; amends 0033 items 3 and 9, 0120 item 7, 0127 item 2; built in P3 before P3b's Detailing. Parked: none
- 2026-12-03T10:55:39.451685900Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-03T10:55:45.112336000Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
