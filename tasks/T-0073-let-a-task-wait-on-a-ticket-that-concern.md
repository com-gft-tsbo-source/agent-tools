---
id: T-01M8S4EC68G3V6A631ZHPH4V18
handle: T-0073
type: task
title: Let a Task wait on a ticket that concerns it
status: done
revision: 13
created: 2026-12-01T15:44:16.088632400Z
updated: 2026-12-09T13:30:20.062556600Z
author: agent:meta
refs:
  - id: T-01M8S4E95854PZPNZSMTSR8ARG
    rel: depends-on
    handle: T-0072
  - id: TICKET-01M8S45RKQ6PNEH39H1F1JJQRH
    rel: input
    handle: TICKET-0122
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
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: input
    handle: TICKET-0117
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
        revision: 3
  - id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
    rel: input
    handle: TICKET-0129
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: ADR-01M8TWYB8VP65FGSC8XR83F7G9
    rel: input
    handle: ADR-0010
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: ADR-01M8TWYME05G6FZ66X4Z7HG8Q9
    rel: input
    handle: ADR-0011
    via:
      - id
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8VHZ0DH385B7BBTTJ9BJKZP
    rel: detailed-by
    handle: TICKET-0128
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
    rel: detailed-by
    handle: TICKET-0129
    pins:
      preflight:
        revision: 3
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
  - name: adr-stop
    id: ADR-0010
  - name: adr-deciding
    id: ADR-0011
outputs:
  - path: prompts/preflight-task.md
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 8
  policy: v1
---
Build the ticket wait of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 8 and 9 and the two-phase stop of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 8, within ADR-0011 (the successor of ADR 0009) and ADR-0010 (the successor of ADR 0003), which T-0066 wrote: `at-task` reads a ticket's status, never writes it or draws a blocking edge.

- **The ref `awaits`** (targets `ticket`), declared in `x-rels` of `types/task.schema.json`; set and removed by the human with `at-task update` and by the Preflight through `refine`, as the field `awaits` (a list of ticket refs that replaces the set, like `depends-on`); its target must exist. It stays after its ticket is resolved, out of scope or withdrawn, as a record. An `update` that changes `awaits` is a precondition change: it moves an `open` Task to `draft`, as an `update` of `description` does, so the Task's Preflight runs once the ticket is decided, whoever set the `awaits`.
- **`show`** prints `awaits` as `[{ticket, status, decided}]` in JSON and one line per ticket in md, `TICKET-NNNN (open)` or `TICKET-NNNN (resolved, decided)`.
- **What concerns a Task**: a ticket that an open Blocker of the Task names by Handle (a `TICKET-NNNN` in its question), that an input glob of the Task matches, or that the Task `awaits`. While such a ticket is unresolved (neither resolved, out of scope nor withdrawn), `next` skips the Task and `start` refuses it (exit 5) with a reason naming the ticket; this holds for every not-done Task that would be handed out, a draft waiting for its Preflight included. Its dependants wait through `depends-on`; nothing else stops. Read the status through the shared ref resolution (`at-roadmap resolve`). A ticket named by an open Blocker changes no behaviour, since the Blocker already stops the line and `start`: it only adds its reason line to `start`'s refusal and to `show`.
- **The Pin**: T-0071 pins the inputs only; add the Task's `awaits` tickets to the `refs` of the Preflight Pin that `finish` writes, checked as an input ticket is (its revision moved and a `content` History entry since the pinned revision; [Detailing T-0071](roadmap/ticket/TICKET-0129-detailing-t-0071-the-preflight-pin.md)), so a ticket's resolution makes the Pin stale and the Task's next hand-out runs the Preflight again.
- **The two-phase stop**: phase 1 still stops the whole line on an open Blocker (exit 10), but in the new shape: `next` and `ready` print `waiting-for-human: [{task, kind: blocked, reason: <question>}]` instead of `blockers`, the entry carrying `ticket` when the question names one. Phase 2 is the human's: set `awaits` on each affected Task with `update`, then `blocker resolve`; no combined command.
- **`next` with only ticket waits left**: exit 10 with the `waiting-for-human` list of T-0069 ([Detailing T-0069](roadmap/ticket/TICKET-0127-detailing-t-0069-the-draft-model.md) item 4), one entry per Task and unresolved concerning ticket, from `awaits` or an input glob alike: `{task, kind: awaits, ticket, reason: awaits TICKET-NNNN (<status>)}`, the status `open` or `claimed`; a Task whose predecessors are not done is not listed.
- **`preflight-task`**: add the step that looks through the Map's open tickets for any that would provide input to the Task and proposes them to the human as a finding of the grilling. The Preflight sets `awaits` through `refine` only to the tickets the human confirms, finishes the Preflight Run and then stops the session without the Execute Run: the Task is no longer ready.

Also update the at-task part of `tools/CLAUDE.md` and the `next` and `ready` descriptions in the contract.

Tests: CLI tests in a scratch Workspace with a roadmap store: each of the three ways a ticket concerns a Task (the Blocker one through `start`'s reasons), `next` handing out an unrelated Task meanwhile, `start` refused, a draft held back, `update` of `awaits` moving an open Task to draft, release after the ticket is resolved (through a Preflight), `show` marking a decided `awaits`, the Blocker stop of kind `blocked`, and `next`'s exit 10 list.

## History

- 2026-12-01T15:44:16.030610100Z r1 agent:meta — created
- 2026-12-02T13:36:48.211934100Z r2 agent:meta update content {description, inputs} — updated
- 2026-12-02T14:19:54.271302200Z r3 agent:meta update content {inputs} — updated
- 2026-12-02T14:58:37.564244100Z r4 agent:meta update content {description, inputs} — updated
- 2026-12-03T08:00:53.326431900Z r5 agent:coder [open → draft] stale lifecycle — preconditions changed since the Preflight: no Pin
- 2026-12-03T08:01:04.564641700Z r6 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-03T08:10:33.192363900Z r7 agent:coder refine content {description, inputs, outputs} — refined
- 2026-12-03T08:10:35.942303500Z agent:coder log lifecycle — Preflight Q1: an update of awaits is a precondition change (open to draft); the ticket wait holds every not-done Task, drafts included
- 2026-12-03T08:10:38.612305700Z agent:coder log lifecycle — Preflight Q2: the Blocker stop prints waiting-for-human entries of kind blocked (ticket when named) instead of blockers
- 2026-12-03T08:10:41.408280200Z agent:coder log lifecycle — Preflight Q3: a ticket named by an open Blocker only adds a reason line to start and show
- 2026-12-03T08:10:44.034018400Z agent:coder log lifecycle — Preflight Q4: exit 10 lists every unresolved concerning ticket (awaits or glob) as kind awaits with reason awaits TICKET-NNNN (<status>)
- 2026-12-03T08:10:46.692487900Z agent:coder log lifecycle — Preflight Q5: show prints awaits as [{ticket, status, decided}], md TICKET-NNNN (resolved, decided)
- 2026-12-03T08:10:49.382266400Z agent:coder log lifecycle — Preflight Q6: inputs ADR-0010 and ADR-0011, output types/task.schema.json added
- 2026-12-03T08:10:52.122352500Z agent:coder log lifecycle — Preflight Q7: preflight-task proposes awaiting tickets in the grilling, sets awaits only on confirmation, finishes and stops without the Execute Run
- 2026-12-03T08:11:01.588321400Z r8 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled seven open points (awaits as a precondition, the blocked stop shape, the Blocker-named ticket, the exit 10 list, show's awaits, ADR inputs and the schema output, the preflight-task step) and refined the Task; waiting for approval
- 2026-12-03T08:14:25.561173300Z r9 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-03T08:14:38.275932300Z r10 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-03T08:29:28.056976800Z agent:coder log lifecycle — Built the ticket wait (TicketWaits in readiness, awaits via update and refine, Pin refs, blocked and awaits entries of waiting-for-human), the preflight-task step and tools/CLAUDE.md; mvn verify green
- 2026-12-03T08:29:58.327084200Z r11 agent:coder [in-progress → in-review] finish lifecycle — finished: Built the ticket wait (TicketWaits: awaits, input globs, Blocker-named tickets; awaits via update and refine, a precondition and pinned) with the blocked and awaits entries of waiting-for-human and the preflight-task step; for review beyond the outputs: show's md prints awaits as a table row per ticket rather than the text 'TICKET-NNNN (resolved, decided)', PreflightPinCliTest now pins decided tickets and covers ticket changes by hand edits since an open matched ticket holds its Task back, the Blocker stop no longer emits blockers, and preflight-task now lists at-roadmap list as an Agent Command; waiting for review
- 2026-12-03T08:47:59.821945400Z r12 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0073
- 2026-12-09T13:30:20.062556600Z r13 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
