---
id: T-01M8S4EC68G3V6A631ZHPH4V18
handle: T-0073
type: task
title: Let a Task wait on a ticket that concerns it
status: open
revision: 4
created: 2026-12-01T15:44:16.088632400Z
updated: 2026-12-02T14:58:37.565252700Z
author: agent:meta
refs:
  - id: T-01M8S4E95854PZPNZSMTSR8ARG
    rel: depends-on
    handle: T-0072
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: one-next
    glob: roadmap/ticket/TICKET-0117-*.md
  - name: detailing-draft
    glob: roadmap/ticket/TICKET-0127-*.md
  - name: detailing-preflight
    glob: roadmap/ticket/TICKET-0128-*.md
  - name: detailing-pin
    glob: roadmap/ticket/TICKET-0129-*.md
outputs:
  - path: prompts/preflight-task.md
rework: 0
attempts: 0
blockers: []
---
Build the ticket wait of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 8 and 9 and the two-phase stop of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 8, within the successor of ADR 0009 that T-0066 wrote: `at-task` reads a ticket's status, never writes it or draws a blocking edge.

- **The ref `awaits`** (targets `ticket`), set and removed by the human with `at-task update` and by the Preflight through `refine`; its target must exist. It stays after its ticket is resolved, out of scope or withdrawn, as a record that `show` marks as decided.
- **What concerns a Task**: a ticket that an open Blocker of the Task names by Handle, that an input glob of the Task matches, or that the Task `awaits`. While such a ticket is unresolved (neither resolved, out of scope nor withdrawn), `next` skips the Task and `start` refuses it (exit 5); its dependants wait through `depends-on`; nothing else stops. Read the status through the shared ref resolution (`at-roadmap resolve`).
- **The Pin**: T-0071 pins the inputs only; add the Task's `awaits` tickets to the `refs` of the Preflight Pin that `finish` writes, checked as an input ticket is (its revision moved and a `content` History entry since the pinned revision; [Detailing T-0071](roadmap/ticket/TICKET-0129-detailing-t-0071-the-preflight-pin.md)), so a ticket's resolution makes the Pin stale and the Task's next hand-out runs the Preflight again.
- **The two-phase stop**: phase 1 stays as it is, an open Blocker stops the line. Phase 2 is the human's: set `awaits` on each affected Task with `update`, then `blocker resolve`; no combined command. The stop on an open Blocker gets its new shape here: phase 2 lists the Task under the kind `blocked` of `waiting-for-human`, which T-0069 built without using it.
- **`next` with only ticket waits left**: exit 10 with the `waiting-for-human` list of T-0069 ([Detailing T-0069](roadmap/ticket/TICKET-0127-detailing-t-0069-the-draft-model.md) item 4), one entry per Task and ticket of kind `awaits` with the reason `awaits TICKET-NNNN (open)`; a Task whose predecessors are not done is not listed.
- **`preflight-task`**: add the step that looks through the Map's open tickets for any that would provide input to the Task, sets `awaits` to each through `refine` and then stops: the Task is no longer ready.

Tests: CLI tests in a scratch Workspace with a roadmap store: each of the three ways a ticket concerns a Task, `next` handing out an unrelated Task meanwhile, `start` refused, release after the ticket is resolved (through a Preflight), `show` marking a decided `awaits`, and `next`'s exit 10 list.

## History

- 2026-12-01T15:44:16.030610100Z r1 agent:meta — created
- 2026-12-02T13:36:48.211934100Z r2 agent:meta update content {description, inputs} — updated
- 2026-12-02T14:19:54.271302200Z r3 agent:meta update content {inputs} — updated
- 2026-12-02T14:58:37.564244100Z r4 agent:meta update content {description, inputs} — updated
