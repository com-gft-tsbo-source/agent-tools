---
id: ADR-01M8BEAV33A79XERVG3XSCJ7Z5
handle: ADR-0009
type: adr
title: Deciding is kept apart from implementing
status: superseded
revision: 5
content-revision: 2
created: 2026-11-26T08:07:43.992044600Z
updated: 2026-12-02T08:26:17.554888100Z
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
submitted:
  by: agent:coder
  at: 2026-11-26T08:12:08.133418000Z
  revision: 3
approved:
  by: human:tsbo
  at: 2026-11-26T08:16:07.484777100Z
  revision: 4
superseded:
  by: human:tsbo
  at: 2026-12-02T08:26:17.554888100Z
  revision: 5
  successor: ADR-01M8TWYME05G6FZ66X4Z7HG8Q9
---
# Deciding is kept apart from implementing

A Transformation has three kinds of work, each with a Tool of its own. The `roadmap` Tool (`at-roadmap`) builds its architecture: Roadmaps, each a Map with one Destination, and the decision tickets that are part of it, of the kinds `research`, `prototype`, `grilling` and `errand`. `at-task`, `at-doc` and their Frontends implement it: Tasks, Groups and the Documents in `docs/`. `prompt-runner` executes it and handles the interaction with the human.

Maps and tickets live in a store of their own, `roadmap/map/` and `roadmap/ticket/` with the index `.agent-tools/index/roadmap.json`, and with their own Document Types, `map` and `ticket`, owned by `at-roadmap`. `at-task` and `at-doc` never see that store, and the Roadmap never writes `docs/` or the Task List. A ticket references ADRs, specs, Tasks and other Documents by Handle, read-only and resolved through the owning Tool's `resolve` ([ADR 0007](ADR-0007-one-handle-namespace-refs-resolved-acros.md)), which the Tools call in-process through their contracts ([ADR 0008](ADR-0008-tools-call-each-other-in-process-through.md)). What both sides need, the Document store, readiness, Run and Lease, History, the document queries, lives in `common`; no Tool imports another Tool's code.

No blocking edge points into another store. A ticket is blocked only by tickets and Maps (`depends-on`), so its readiness and the cycle check stay within the roadmap store; an ADR, spec or Task is referenced with `derives-from` or `implements`. Decided work that has to be implemented first waits in the Roadmap as an `errand` ticket. A decision that surfaces while implementing goes back through the Blocker protocol: the Blocker names a new ticket, and the human or `prompt-runner` bridges the two stores; neither Tool knows the other's state.

We chose this because deciding and implementing are different loops. Mapping tickets onto Tasks works technically but mixes them: the Orchestrator's `next` would hand a grilling ticket to an Agent, and a disabled Group would hide the frontier. A separate store keeps the frontier of open decisions in view and lets either side change without the other. Blocking edges across stores would hide deadlocks: a Task's Blocker naming a ticket is an edge in neither store, so no cycle check could see it.

## Considered Options

- **Tickets as Tasks in the Task List** (the wayfinder skill on `at-task` and `at-doc`): no new Tool, but deciding and implementing share one `next`, Agents get grilling tickets, and the frontier disappears behind Groups.
- **Tickets as Documents in `docs/`** (a type of `at-doc`): one store less, but the lifecycle of a Document (draft, review, approved) is not a ticket's (open, claimed, resolved), and `at-doc` would carry claiming and blocking.
- **Blocking edges from tickets to Tasks** (a ticket waits for a Task directly): simpler to state, but readiness and cycles would span two stores, and a deadlock through a Blocker would go unseen.

## Consequences

- `types/map.schema.json` and `types/ticket.schema.json` name `x-owner: at-roadmap`; every Tool that loads the types needs `at-roadmap` installed, and the Tools that load them in their tests take `roadmap` as a test dependency.
- `at-roadmap` refuses a `depends-on` target that is no ticket or Map (exit 5), and `lint` reports one as an error. For the cycle check a Map counts as blocked by its tickets.
- Implementation waits as an `errand`; feedback from implementation comes back through Blockers, never through an edge between the stores.
- The parts both sides need go into `common` before a second Tool uses them.
