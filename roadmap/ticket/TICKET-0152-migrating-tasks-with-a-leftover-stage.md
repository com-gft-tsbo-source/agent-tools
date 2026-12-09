---
id: TICKET-01M9D5ESK7P7CB4G7RJFS6STWT
handle: TICKET-0152
type: ticket
title: Migrating Tasks with a leftover stage
status: resolved
revision: 3
created: 2026-12-09T10:26:47.046756200Z
updated: 2026-12-09T10:34:24.927669900Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: amends
    handle: TICKET-0149
kind: grilling
gist: 'Migrating Tasks with a leftover stage: at-migrate''s write applies at-task''s
  normalisation of stage and check-return (0132 item 3), reported per Task, the one
  exception to 0149 item 14; a guard refuses any other change of a Task (exit 5, the
  rest goes on); T-0117 compares against a fresh inventory.'
resolved: 2026-12-09T10:34:24.916012200Z
---
# Migrating Tasks with a leftover stage

## Question

TICKET-0149 item 13 has at-migrate write every Task through at-task's code, whose TaskStatus.settle removes a stage the status does not carry; item 14 wants stage, status, the body and every other field byte-identical. T-0073 to T-0076 and T-0083 are done, store stage: execute and carry preflight-pin (P3 review finding 19, reviews/phase-5b-baseline.md). How does the migration treat them, and how does it guarantee item 14?

## Resolution

Grilled with the human on 2026-12-09 after T-0113 (P5b baseline) found the conflict (its History holds the rounds). Amends [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) items 13 and 14; [Task status and Stage as one value](TICKET-0132-task-status-and-stage-as-one-value.md) item 3 stands.

1. **The normalisation of at-task's writes**: `at-migrate` writes through `at-task`'s code (0149 item 13), so its write applies `TaskStatus.settle`, which removes a `stage` or `check-return` the Task's status does not carry, as 0132 item 3 decides for the next write of a Task. It never removes `stage: quality-check`, `status` or a `quality-check` block. That is the one exception to 0149 item 14's byte-identical rule. The dry run and the report list it per Task; at `6d76d7a` it concerns T-0073 to T-0076 and T-0083 (`stage: execute` on `done`, P3 review finding 19).
2. **The guard**: before each write `at-migrate` compares the Task as it would be written with the Task as stored, leaving out its own fields (`preflight-pin` removed, the `input` and `detailed-by` refs and the Pins on `awaits` refs added, `preflight-validation` added, the History line `migrate`) and the normalisation of item 1. Any other difference, in the frontmatter or the body (a U+FFFD included), refuses that Task: it stays unwritten, the report lists it as refused, and the run goes on with the rest.
3. **The exit code** (T-0116): when the guard refused a Task, `--apply` writes the other Tasks and the report and exits 5, printing the report like `lint`'s; a second run after the cause is fixed completes the migration. T-0116 tests the guard and the normalisation.
4. **The comparison base of T-0117**: T-0117 takes the inventory again right before the dry run (the Tasks with `preflight-pin`, pending Quality checks, files with U+FFFD, Tasks with a leftover `stage`), compares the report with it and explains the difference from [the baseline](../../architecture/roadmap/reviews/phase-5b-baseline.md), since the Preflights run before T-0115's code still write a legacy `preflight-pin`.

## History

- 2026-12-09T10:26:46.966322800Z r1 agent:meta ticket create content — created
- 2026-12-09T10:28:39.719902900Z agent:meta log lifecycle — Round 1: Q1 Which decision wins [decision] — TICKET-0132 item 3 wins: the migration's at-task write applies at-task's normalisation (TaskStatus.settle: stage and check-return against the status, never a quality-check block or status); TICKET-0149 item 14 gets exactly that exception; the dry run and report list it per Task; Q2 Guard [decision] — at-migrate compares the Task as written with the Task as stored, leaving out its own fields (preflight-pin removed, input/detailed-by refs and awaits Pins added, preflight-validation added, the migrate History line) and the Q1 normalisation; any other difference in frontmatter or body refuses that Task (listed as refused, left unwritten), the run goes on, exit non-zero; tested in T-0116
- 2026-12-09T10:32:06.794289300Z agent:meta log lifecycle — Round 2: Q3 Exit code when the guard refuses [Task: T-0116] — exit 5 after writing the other Tasks and the report, the report body printed like lint's; a second run after the fix completes it; Q4 T-0117's comparison base [detail: T-0117, taken in] — T-0117 takes the inventory again right before the dry run (Tasks with preflight-pin, pending Quality checks, U+FFFD files, Tasks with a leftover stage), compares the report with it and explains the difference from the baseline
- 2026-12-09T10:34:06.644340900Z agent:meta log lifecycle — Closing: shared understanding confirmed by the human; decisions as in rounds 1 and 2; nothing parked
- 2026-12-09T10:34:23.193988700Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-09T10:34:24.920036900Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
