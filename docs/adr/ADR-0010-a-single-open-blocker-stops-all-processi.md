---
id: ADR-01M8TWYB8VP65FGSC8XR83F7G9
handle: ADR-0010
type: adr
title: An open Blocker stops the line until the human triages it
status: approved
revision: 4
content-revision: 2
created: 2026-12-02T08:11:39.698638800Z
updated: 2026-12-02T08:26:28.710972900Z
author: human:tsbo
refs:
  - id: ADR-01M7MR02CT4VN2ZBBEE666Z818
    rel: supersedes
    handle: ADR-0003
  - id: ADR-01M8TWYME05G6FZ66X4Z7HG8Q9
    rel: depends-on
    handle: ADR-0011
    revision: 2
  - id: T-01M8S4B4QNBSZEASGNAWD2Z9V5
    rel: derives-from
    handle: T-0066
submitted:
  by: agent:meta
  at: 2026-12-02T08:13:51.683161400Z
  revision: 3
approved:
  by: human:tsbo
  at: 2026-12-02T08:26:28.697064800Z
  revision: 4
---

# An open Blocker stops the line until the human triages it

When any Task in a Workspace has an open Blocker, the Agent Commands `next` and `ready` return no Task and exit 10 ("waiting for the human"). They do this even if unrelated Tasks are ready. Agents run sequentially in Planned Order by default, and an answer often changes assumptions that Tasks which look unrelated also rely on, so no Agent builds past an unanswered question. The stop lasts until the human has triaged the Blocker, not until its question is decided.

A Blocker that names a ticket left open, a decision missing or contradicted for a coming Task, is triaged in two phases ([An uninterrupted Task List](../../roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 8). Phase 1 is the stop above. The human, not the Agent, starts phase 2: they set an `awaits` ref to the ticket on each Task it affects with `at-task update`, then resolve the Blocker. From then on only those Tasks wait on the ticket, each on its own, and their dependants through `depends-on`; `next` hands out the rest. The wait is part of the Task's readiness, as a Blocker is, and ends when the ticket is resolved, ruled out or withdrawn ([ADR 0011](ADR-0011-deciding-is-kept-apart-from-implementing.md)). A Blocker that names no ticket ends with its answer, as before. A decision taken with the human in a session, such as a Detailing's grilling, is triaged and resolved in place and stops nothing; only a ticket left open stops.

We chose this because the first phase keeps the strongest guarantee for the time it matters: until the human has looked at the question, nobody knows which Tasks it touches. Once the human has named them, stopping every other Task costs throughput and buys nothing. A ticket may take long to decide, and the Task List goes on meanwhile; building on a wrong guess still cannot happen, since the affected Tasks wait.

## Considered Options

- **Only dependent Tasks wait**, from the first moment (an option of ADR 0003): maximises throughput, but relies on every implicit dependency being declared. Lint can only warn about implicit dependencies, not prove that none are missing. Two phases take it in only after the human has named the affected Tasks.
- **A single stop until the ticket is resolved**: the strongest guarantee, but a ticket that takes long to decide holds up the whole Task List, Tasks it does not touch included.
- **Tasks In Review also stop the line**: rejected, as in ADR 0003. Tasks that depend on a Task in review already wait because it isn't `done`, and stopping everything else would make every human review a bottleneck.

## Consequences

- The Orchestrator's stop event and Stop Summary name the Blocker(s) that stopped the line.
- Raising a Blocker is cheap for Agents and is the expected reaction to uncertainty (see `_partials/blocker-protocol`). In return, the human is expected to triage promptly; deciding may take longer.
- When only ticket waits are left, `next` exits 10 with the `waiting-for-human` list, one entry per waiting Task with the reason `awaits TICKET-NNNN (open)`; a Task whose predecessors are not done is not listed ([Detailing P3](../../roadmap/ticket/TICKET-0122-detailing-p3.md) item 8).
- An `awaits` ref stays after its ticket is decided, as a record. Before the waiting Tasks are handed out again they are adapted to the decision: by a Detailing, or by the Task's Preflight, which the ticket's resolution runs again.
- Details: [Task model](../../roadmap/ticket/TICKET-0007-task-model.md), [An uninterrupted Task List](../../roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md).
