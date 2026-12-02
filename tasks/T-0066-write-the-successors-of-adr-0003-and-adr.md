---
id: T-01M8S4B4QNBSZEASGNAWD2Z9V5
handle: T-0066
type: task
title: Write the successors of ADR 0003 and ADR 0009
status: open
revision: 2
created: 2026-12-01T15:42:30.162309400Z
updated: 2026-12-01T15:44:59.002451500Z
author: agent:meta
refs: []
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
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
  - name: adr-0003
    id: ADR-0003
  - name: adr-0009
    id: ADR-0009
outputs:
  - type: adr
  - type: adr
rework: 0
attempts: 0
blockers: []
---
Write the two ADRs that P3 owes, as successors of ADR 0003 and ADR 0009, through `at-doc` as `architecture/CLAUDE.md` ("ADRs and specs") describes. They come first because what they record is decided. `supersede` is a human command: ask with one `at-task blocker add` for `at-doc supersede ADR-0003` and `at-doc supersede ADR-0009`, as T-0037 did for ADR-0006; once the human has run them, give each new draft a `derives-from` ref to this Task (the outputs `adr` check for it), write its text, `revise` and `submit` it before `finish`. The human approves them.

1. **Successor of ADR 0003** (input `adr-0003`): the two-phase stop of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 8. Phase 1: an open Blocker still stops the whole line until the human has triaged it. Phase 2, started by the human: the human sets an `awaits` ref on each affected Task with `at-task update` and resolves the Blocker; from then on only those Tasks wait, each on its own, and their dependants through `depends-on`; `next` hands out the rest. A decision taken with the human in a session stops nothing. Considered Options: ADR 0003's own (only dependent Tasks wait; In Review stops the line) and a single stop until the ticket is resolved.
2. **Successor of ADR 0009** (input `adr-0009`), one ADR covering 0116, [One next across Tasks and tickets](roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md) and [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 11: deciding stays apart from implementing; `at-task` may read a ticket's status (through `at-roadmap resolve`), never write it or draw a blocking edge; no deadlock can arise, since no ticket waits on a Task (`depends-on` targets only tickets and Maps); the list of ticket kinds gains `detail` (0116 item 4). Considered Options: `at-task` reads nothing of the roadmap store (0120 item 11); a shared `next` that would hand a grilling ticket to an Agent, answered by `driver` (0117 item 7).

Keep the form of the existing ADRs in `docs/adr/`. Check that `at-doc lint` is clean.

## History

- 2026-12-01T15:42:30.117050300Z r1 agent:meta — created
- 2026-12-01T15:44:59.002451500Z r2 agent:meta — updated title, group, role, review, labels, inputs, outputs, description
