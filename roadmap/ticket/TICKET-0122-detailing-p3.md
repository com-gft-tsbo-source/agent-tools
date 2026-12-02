---
id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
handle: TICKET-0122
type: ticket
title: Detailing P3
status: resolved
revision: 3
created: 2026-12-01T15:39:33.908050000Z
updated: 2026-12-01T15:45:54.038111700Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'Detailing P3: T-0066 to T-0079 in the order of 0116, the History line grammar,
  the preflight-pin field, the end of a Preflight Run, the default switched on by
  T-0072, phase 2 of the stop through update and blocker resolve, redo --to, Detail
  P3b last.'
resolved: 2026-12-01T15:45:54.036600200Z
---
# Detailing P3

## Question

How the Tasks of P3 are cut and ordered, and the implementation detail TICKET-0120 and TICKET-0116 leave to the detailing of P3 (History line grammar, the Preflight Pin, the end of a Preflight Run, the two-phase stop, next with only ticket waits left).

## Resolution

Grilled with the human on 2026-12-01 (Group `p3`; the session is recorded in T-0065). Details the Tasks T-0066 to T-0079 of Group `p3` (G-0003); the kind `detail` does not exist yet, so this is a `grilling` ticket "Detailing …" as [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) item 10 says, migrated by T-0076. It pins down the implementation of [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md), 0116 and [The Preflight in P3: existing Tasks and the block](TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md), without amending them.

1. **The Tasks, in this order**: T-0066 the successors of ADR 0003 and ADR 0009; T-0067 the machine-readable History; T-0068 the kind `detail`; T-0069 the draft model; T-0070 the Preflight block and `refine`; T-0071 the Preflight Pin; T-0072 the template `preflight-task`; T-0073 the ticket waits; T-0074 the grilling skill; T-0075 the Detail step and the templates on `detail`; T-0076 the migration; T-0077 the P3 review; T-0078 Close P3; T-0079 Detail P3b. T-0068 and T-0069 follow T-0067 and are independent of each other. Roles: coder for T-0067 to T-0073, meta for T-0066, T-0074 to T-0076, T-0078 and T-0079, reviewer for T-0077; all `review: human`, no-code Tasks labelled `no-code`. Branches `p3/<short-name>`.
2. **The phase file** gets Deliverables and a Done-when list; that is planning, not Detailing (0116 item 6). Done when includes that the Tasks from T-0073 on went through the Preflight, that one Task waited on a ticket by itself while the rest went on, and that both ADR successors are approved.
3. **History line grammar**: `- <instant> [r<rev>] <author> [run <Run>] [[<from> → <to>]] <operation> <content|lifecycle> [{<field>, …}] — <message>`. Every new line carries operation and class, `log` entries included; `{fields}` replaces the free text "updated …"; a line is structured only when its operation is known. `task` and `roadmap` write History; History imported through `at-wayfinder` is marked `import content`.
4. **The Preflight Pin** is a frontmatter field `preflight-pin: {revision, refs: {<Handle>: <rev>}, matches: [<Handle>…]}`, written at the end of the Preflight Run and printed by `show`. `refs` includes the `awaits` tickets, so a resolution makes the Pin stale; globs that match plain files are ignored.
5. **The end of a Preflight Run**: `finish` with `stage: preflight` checks no outputs, writes the Pin and moves the Task to `open` with `stage: execute`, or to `awaiting-approval` when `refine` changed it under `approve: human`. A Preflight that set an `awaits` ends the same way; the Task is `open` but not ready until the ticket is decided, then the stale Pin sends it to `draft`.
6. **When the default switches on**: T-0070 applies the Preflight only to Tasks that carry a block explicitly; T-0072 switches the default on for every Task with a prompt as its last step, once `preflight-task` exists. The dogfooding starts with T-0073.
7. **The two-phase stop**: phase 2 is the human's: set `awaits` on each affected Task with `at-task update` (a human command; the Preflight sets it through `refine`), then `blocker resolve`; no combined command.
8. **`next` with only ticket waits left**: exit 10 with the `waiting-for-human` list, one entry per Task and ticket of kind `awaits` with the reason `awaits TICKET-NNNN (open)`; a Task whose predecessors are not done is not listed.
9. **`reopen --to`** of 0080 item 5 is `redo --to draft|open`, default `open`; at-task gets no `reopen` command.
10. **Detail P3b** is the last Task of P3 (0116 item 1). It names [Re-scoping P3 and P5 to the Roadmap](TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) by input glob and so waits on it by itself once T-0073 is built.

## History

- 2026-12-01T15:39:33.848646200Z r1 agent:meta — created
- 2026-12-01T15:45:46.637342300Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T15:45:54.038111700Z r3 agent:meta [claimed → resolved] — resolved
