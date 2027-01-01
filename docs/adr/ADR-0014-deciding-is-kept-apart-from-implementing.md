---
id: ADR-01MB9JNWTFYYV4YAH9NQX78YRK
handle: ADR-0014
type: adr
title: Deciding is kept apart from implementing
status: approved
revision: 3
content-revision: 2
created: 2027-01-01T21:32:17.107854960Z
updated: 2027-01-01T21:58:56.099097512Z
author: agent:coder
refs:
  - id: T-01M841PGGT8Z59MJFQ5BKDBQ2G
    rel: derives-from
    handle: T-0038
  - id: ADR-01M86SHF905RQ5RVHXME2C4YEZ
    rel: depends-on
    handle: ADR-0007
  - id: ADR-01M86SNBT4XJ4ANC7AAGX6F0YT
    rel: depends-on
    handle: ADR-0008
  - id: T-01M8S4B4QNBSZEASGNAWD2Z9V5
    rel: derives-from
    handle: T-0066
  - id: T-01M9TAPBBQMZTD3VMY6QWNWQT2
    rel: derives-from
    handle: T-0135
  - id: T-01MB139B4BEC8FFXQV2ZRNM0FV
    rel: derives-from
    handle: T-0144
  - id: T-01MB9GWT84SSWS6SZHDSNPQ7QR
    rel: derives-from
    handle: T-0190
  - id: ADR-01MB1JP5HGB855T8DPFZ5DCQEJ
    rel: supersedes
    handle: ADR-0013
approved:
  by: human:brunko
  at: 2027-01-01T21:58:56.098743567Z
  revision: 3
---
# Deciding is kept apart from implementing

A Transformation has three kinds of work, each with a Tool of its own. The `roadmap` Tool (`at-roadmap`) builds its architecture: Roadmaps, each a Map with one Destination, and the decision tickets that are part of it, of the kinds `research`, `prototype`, `grilling` and `errand`, beside them the `detail` tickets that record the decisions of one Detailing for several Tasks. `at-task`, `at-doc` and their Frontends implement it: Tasks, Groups and the Documents in `docs/`. `prompt-runner` executes it and handles the interaction with the human.

Maps and tickets live in a store of their own, `roadmap/map/` and `roadmap/ticket/` with the index `.agent-tools/index/roadmap.json`, and with their own Document Types, `map` and `ticket`, owned by `at-roadmap`. `at-doc` never sees that store; `at-task` reads from it only what the readiness and the Preflight of its own Tasks need, a ticket's status, revision and refs and, where these do not suffice, its History, through `at-roadmap`'s contract, and never writes it. The Roadmap never writes `docs/` or the Task List. A ticket references ADRs, specs, Tasks and other Documents by Handle, read-only and resolved through the owning Tool's `resolve` ([ADR 0007](ADR-0007-one-handle-namespace-refs-resolved-acros.md)), which the Tools call in-process through their contracts ([ADR 0008](ADR-0008-tools-call-each-other-in-process-through.md)). What both sides need, the Document store, readiness, Run and Lease, History, the document queries, lives in `common`; no Tool imports another Tool's code.

No blocking edge points into another store. A ticket is blocked only by tickets and Maps (`depends-on`), so its readiness and the cycle check stay within the roadmap store; an ADR, spec or Task is referenced with `derives-from` or `implements`. Decided work that has to be implemented first waits in the Roadmap as an `errand` ticket. A decision that surfaces while implementing goes back through the Blocker protocol: the Blocker names a new ticket, which the human triages ([ADR 0010](ADR-0010-a-single-open-blocker-stops-all-processi.md)).

A Task waits on a ticket without an edge. A ticket concerns a not-done Task when an open Blocker of the Task names it, an input glob of the Task matches it, or the Task has an `awaits` ref to it. While such a ticket is unresolved (not resolved, ruled out or withdrawn), `at-task next` skips the Task and `start` refuses it; its dependants wait through `depends-on`. This is the Task's readiness, as a Blocker's is, and it stops nothing else.

A fourth way needs the human's answer first. An undecided ticket that directly amends a ticket the Task has as an input, or names in its own description, may change what the Task builds on, or may not matter to it. Until the human has triaged the pair, the Task is not ready: `start` refuses it, and `next` stops when only this holds back the Task whose turn it is. "Waits" becomes an `awaits` ref; "does not wait" is recorded in the Task with its reason and asked again when what it was given for changes. An Agent may only answer "waits". Once such a ticket is resolved it belongs to what the Task's Preflight checks, so a Task preflighted before it gets a new Preflight. `at-task` derives all this from the tickets' `amends` refs; neither store gets an edge, and the ticket knows nothing of the Task ([Open tickets that amend a Task's inputs](../../roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md)).

No deadlock can arise, since no ticket waits on a Task: `depends-on` targets only tickets and Maps.

Handing out across the stores is the bridge's work, not either store's: `at-prompt-runner next` gives one order over both. It only shows and claims nothing; it hands out what an Agent may do, a ticket by its `driver`, and stops where the human is needed, at a human-driven ticket for one. The exact order is no part of this decision: the tickets hold it, and one that changes it amends them without a new ADR ([One next across Tasks and tickets](../../roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md), [The order and the stops of at-prompt-runner next](../../roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md), [Interaction Modes in the Tools](../../roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md)).

We chose this because deciding and implementing are different loops. Mapping tickets onto Tasks works technically but mixes them: a disabled Group would hide the frontier, and an open decision would look like work to be done. A separate store keeps the frontier of open decisions in view and lets either side change without the other. Blocking edges across stores would hide deadlocks: a Task's Blocker naming a ticket is an edge in neither store, so no cycle check could see it. Reading tickets is enough for a Task to wait on them and safe, since waits run only from Tasks to tickets. Whether an amendment matters to a Task is a judgement no Tool can make, and a wrong "does not wait" builds on a decision about to change, so the human gives it.

## Considered Options

- **Tickets as Tasks in the Task List** (the wayfinder skill on `at-task` and `at-doc`): no new Tool, but deciding and implementing share one store and one lifecycle, and the frontier disappears behind Groups.
- **Tickets as Documents in `docs/`** (a type of `at-doc`): one store less, but the lifecycle of a Document (draft, review, approved) is not a ticket's (open, claimed, resolved), and `at-doc` would carry claiming and blocking.
- **Blocking edges from tickets to Tasks** (a ticket waits for a Task directly): simpler to state, but readiness and cycles would span two stores, and a deadlock through a Blocker would go unseen.
- **`at-task` reads nothing of the roadmap store** (ADR 0009 as it stood): the stores stay fully apart, but `at-task next` hands out a Task whose input an open ticket would provide as long as no Blocker names it, and a Task can wait on a ticket only while a Blocker stops the whole line.
- **An undecided amending ticket makes the Task wait by itself**: no question to the human, but every open idea about an old decision would hold up all Tasks that build on it.
- **An undecided amending ticket is only reported**: nothing stops, but the Task is built on what is about to change, and the report is read too late.
- **A shared `next` over tickets and Tasks**: rejected by ADR 0009 because it would hand a grilling ticket to an Agent. A ticket's `driver` answers that: only an agent-driven ticket (`research`, an `errand` with `driver agent`) is handed out, a human-driven one (`grilling`, `prototype`, an `errand` with `driver human`) stops. It lives in `at-prompt-runner`; `at-task next` and `at-roadmap next` stay within their stores.

## Consequences

- `types/map.schema.json` and `types/ticket.schema.json` name `x-owner: at-roadmap`; every Tool that loads the types needs `at-roadmap` installed, and the Tools that load them in their tests take `roadmap` as a test dependency. `at-task` calls `at-roadmap` in-process: `resolve` for the status of the tickets that concern a Task, one `list` per invocation for what amends what, and `ticket show` for a ticket's History.
- `at-roadmap` refuses a `depends-on` target that is no ticket or Map (exit 5), and `lint` reports one as an error. For the cycle check a Map counts as blocked by its tickets.
- `awaits` is a Task ref to a ticket, set by the Task's Preflight through `refine` or by the human at triage. `at-task` treats it as no dependency and only checks that its target exists; it stays after the ticket is decided, as a record that `show` marks as decided.
- An `amends` ref reaches into the Task List: a new one on an undecided ticket can stop `at-task next` until the human has run `at-task triage`, and the resolution of such a ticket sends Tasks back to their Preflight. `at-task affected <ticket>` shows which ones, done Tasks included.
- The Preflight writes the tool-owned rel `amended-by` on a Task for each resolved ticket that amends what it builds on, a record with a Pin and no wait.
- A `detail` ticket names the Tasks it details in its field `tasks` and the decision tickets whose implementation it pins down with the rel `details`, never `amends`. It is created, claimed and resolved in one go, never stops the work, and `at-roadmap show` lists it under "Details", neither in Decisions so far nor in the frontier or `next`.
- Implementation waits as an `errand`; feedback from implementation comes back through Blockers and ticket waits, never through an edge between the stores.
- The parts both sides need go into `common` before a second Tool uses them.

## History

- 2027-01-01T21:32:17.058613418Z r1 agent:coder supersede content — created as the successor of ADR-0013
- 2027-01-01T21:33:21.322034679Z r2 agent:coder revise content — revised
- 2027-01-01T21:58:56.099097512Z r3 human:brunko [draft → approved] approve lifecycle — approved
