---
id: T-01M8S4B4QNBSZEASGNAWD2Z9V5
handle: T-0066
type: task
title: Write the successors of ADR 0003 and ADR 0009
status: done
revision: 9
created: 2026-12-01T15:42:30.162309400Z
updated: 2026-12-02T08:24:07.334451800Z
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
blockers:
  - id: B1
    question: Please run 'dist/bin/at-doc supersede ADR-0003 --revision 1' and 'dist/bin/at-doc
      supersede ADR-0009 --revision 4' (supersede is a human command). They start
      the drafts of the two successors; I then add the derives-from refs, write their
      text, revise and submit them, and finish T-0066.
    raised-by: agent:meta
    raised: 2026-12-02T08:11:10.866379900Z
    answer: 'Done: both successors started.'
    resolved-by: human:tsbo
    resolved: 2026-12-02T08:12:03.105762700Z
---
Write the two ADRs that P3 owes, as successors of ADR 0003 and ADR 0009, through `at-doc` as `architecture/CLAUDE.md` ("ADRs and specs") describes. They come first because what they record is decided. `supersede` is a human command: after `start`, ask with one `at-task blocker add` for `dist/bin/at-doc supersede ADR-0003 --revision 1` and `dist/bin/at-doc supersede ADR-0009 --revision 4`, as T-0037 did for ADR-0006; once the human has run them and resolved the Blocker, `start` again, give each new draft a `derives-from` ref to this Task (the outputs `adr` check for it), write its text, `revise` and `submit` it before `finish`. The human approves them. The title is no Tool field: edit it in the file, then `revise`.

1. **Successor of ADR 0003** (input `adr-0003`), titled "An open Blocker stops the line until the human triages it": the two-phase stop of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 8. Phase 1: an open Blocker still stops the whole line until the human has triaged it. Phase 2, started by the human: the human sets an `awaits` ref on each affected Task with `at-task update` and resolves the Blocker; from then on only those Tasks wait, each on its own, and their dependants through `depends-on`; `next` hands out the rest. A decision taken with the human in a session stops nothing. Considered Options: ADR 0003's own (only dependent Tasks wait; In Review stops the line) and a single stop until the ticket is resolved. Consequences: keep ADR 0003's (the Stop Summary names the Blockers; raising a Blocker is cheap, the human answers promptly); add that `next` with only ticket waits left exits 10 with the `waiting-for-human` list, one entry per Task with the reason `awaits TICKET-NNNN (open)` ([Detailing P3](roadmap/ticket/TICKET-0122-detailing-p3.md) item 8), and that once the ticket is decided the waiting Tasks are adapted (by a Detailing, from P3 on by the Preflight run again) before they are handed out. Link [Task model](roadmap/ticket/TICKET-0007-task-model.md) and 0116 at their paths under `roadmap/ticket/`, not ADR 0003's old `architecture/roadmap/tickets/` path. Besides `derives-from` this Task, it gets a `depends-on` ref to the successor of ADR 0009.
2. **Successor of ADR 0009** (input `adr-0009`), keeping the title "Deciding is kept apart from implementing" and the refs the supersede copies: one ADR covering 0116, [One next across Tasks and tickets](roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md) and [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 11: deciding stays apart from implementing; `at-task` may read a ticket's status (through `at-roadmap resolve`) for its own readiness, never write it or draw a blocking edge; no deadlock can arise, since no ticket waits on a Task (`depends-on` targets only tickets and Maps); the list of ticket kinds gains `detail` (0116 item 4). The combined order of Tasks, tickets and the Map belongs to `at-prompt-runner next` (0117); until it exists the human walks that order by hand. Record no phase in the ADR. Considered Options: `at-task` reads nothing of the roadmap store (0120 item 11); a shared `next` that would hand a grilling ticket to an Agent, answered by `driver` (0117 item 7).

Keep the form of the existing ADRs in `docs/adr/`. Check that `at-doc lint` is clean. Work on branch `p3/adr-successors`; it also carries this Detailing (all its points are Task-level, so no ticket).

## History

- 2026-12-01T15:42:30.117050300Z r1 agent:meta — created
- 2026-12-01T15:44:59.002451500Z r2 agent:meta — updated title, group, role, review, labels, inputs, outputs, description
- 2026-12-02T08:11:00.105672000Z r3 agent:meta — updated description
- 2026-12-02T08:11:09.016961900Z r4 agent:meta [open → in-progress] — started
- 2026-12-02T08:11:10.866379900Z r5 agent:meta [in-progress → open] — blocker raised: Please run 'dist/bin/at-doc supersede ADR-0003 --revision 1' and 'dist/bin/at-doc supersede ADR-0009 --revision 4' (supersede is a human command). They start the drafts of the two successors; I then add the derives-from refs, write their text, revise and submit them, and finish T-0066.
- 2026-12-02T08:12:03.105762700Z r6 human:tsbo — blocker B1 resolved: Done: both successors started.
- 2026-12-02T08:12:28.999034000Z r7 agent:meta [open → in-progress] — started
- 2026-12-02T08:14:04.115875000Z r8 agent:meta [in-progress → in-review] — finished: ADR-0010 (successor of ADR-0003: an open Blocker stops the line until the human triages it, then only the Tasks given an awaits ref wait) and ADR-0011 (successor of ADR-0009: at-task reads a ticket's status for readiness, never writes it or draws an edge; kind detail; the combined next in at-prompt-runner with driver) are written, lint clean and submitted. Beyond the outputs, review that ADR-0011 keeps ADR-0009's derives-from T-0038 beside T-0066, the reworded first Considered Option and the 'why' paragraph of ADR-0011 (the grilling-ticket argument moved into the new shared-next option), and T-0066's description, which now carries the Task-level Detailing points.; waiting for review
- 2026-12-02T08:24:07.333452100Z r9 human:tsbo [in-review → done] — approved in REVIEW-0064
