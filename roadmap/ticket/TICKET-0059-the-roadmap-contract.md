---
id: TICKET-01M8EGSPYFX2SFR0KW57AH75GE
handle: TICKET-0059
type: ticket
title: The roadmap contract
status: resolved
revision: 1
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-11-27T12:48:31.695019700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: depends-on
    handle: TICKET-0047
  - id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
    rel: depends-on
    handle: TICKET-0058
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: amends
    handle: TICKET-0047
kind: grilling
gist: 'types `roadmap` (`MAP-`) and `ticket` (`TICKET-`), `x-owner: at-roadmap`, under
  `roadmap/<type>/`; ticket fields `kind`, `driver`, `gist`, `reason`, the Map as
  the one `part-of` ref first in `refs`, blocking as `depends-on` refs, cycles refused,
  frontier in creation order; tickets `open → claimed → resolved | out-of-scope |
  withdrawn`, Maps `active → reached`; Decisions so far and ruled-out lines generated
  on `show`; stops 14, 10, 11; Lease per kind (240 min grilling/prototype, 120 research/errand),
  renewed by `log`.'
resolved: 2026-11-27T12:48:31.616106300Z
---
# The roadmap contract

## Question

[The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) fixes the model of the `roadmap` Tool. What does its `openapi.yaml` look like in detail, and what is recorded as an ADR?

The operation set agreed in the session, Agent Commands marked ★:

- **Roadmap**: `create` (the Map with Destination and Notes), `list`, `show` (the Map with its generated index), `update` (the hand-kept sections, with `--revision`), `reach` (human only).
- **Ticket**: `ticket create` (type, question, `--blocked-by`), `ticket update` (including blocking edges for the second pass), `ticket show`★.
- **Work**: `frontier`★, `next --claim`★, `claim`★, `resolve`★ (Resolution, `gist`, refs), `log`★, `release`, `recover`.
- **Scope**: `rule-out` (to `out-of-scope` with a reason; the Out of scope line is generated).
- **Checks**: `graph`, `lint` (including references into other stores), `reindex`, `resolve` (the batch leaf operation every owning Executable offers, per [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) item 5; `roadmap` and `ticket` carry `x-owner: at-roadmap`).

**Frontier and graph serve different readers.** Wayfinder uses the frontier twice: the Agent takes "the open, unblocked, unclaimed children, first in order", and the human sees what is takeable "visually, without opening the map". `graph` is the human's view only: Mermaid has to be parsed, carries no order, draws resolved, claimed and blocked tickets alongside, and gives no stop signal. The Agent reads `frontier`. Proposed shape:

- **Output**: the takeable tickets as JSON, in order: `handle`, `title`, `type`, `driver` (HITL or AFK, per 047 item 10), and the resolved tickets that blocked it (Handle and `gist`), so the Agent sees the context the ticket rests on. `--format md` for the human, like `list`.
- **Stops**, by analogy with `at-task next` (exit 10, 11, 14): one code for "frontier empty, but tickets are still claimed or blocked" (wait); one for "nothing open, Destination not `reached`" (the human decides on `reach`, or fog graduates into new tickets); one for "Map `reached`" (nothing left). `next --claim` stops the same way.

To settle: the Document Types and their schemas (`roadmap`/Map, `ticket`), Handle prefixes, the body skeletons, the fields (`type`, `driver`, `gist`, blocking), the relation `amends`, the refusals (second claim in one Run, `reach` by an Agent), the exit code values of the stops above and whether they reuse `at-task`'s, the per-type Lease lengths, and the ADR(s) to write (the separate store and the roles of the three Tools).

## Resolution

> Amended by [Detailing the roadmap scope commands](TICKET-0098-detailing-the-roadmap-scope-commands.md): item 6: `reach` is refused while a ticket of the Map is claimed; item 14: `reach` by an Agent is refused by an author check (exit 5), since `approve` has none.

> Amended by [Detailing the roadmap claiming commands](TICKET-0097-detailing-the-roadmap-claiming-commands.md): item 10: without a Map, `frontier` and `next` span all active Maps in creation order; item 11: the stops across Maps, a ticket blocked only from outside its Map stops as 10 `waiting-for-human`; item 13: `roadmap.lease-minutes` is a mapping keyed by kind; of the starred commands only `frontier` carries `x-agent`.

> Amended by [Detailing the roadmap store](TICKET-0084-detailing-the-roadmap-store.md): item 1: the Map's type is `map`; item 3: `depends-on` points only at tickets and Maps, never into the Task List; item 4: `part-of` and `amends` are declared in `ticket.schema.json`; item 5: for the cycle check a Map depends on its tickets; the ticket's Resolution is written by `ticket resolve`, `resolve` stays the batch leaf operation.

> Amended by [Listing and linting by name](TICKET-0078-listing-and-linting-by-name.md): `lint [<refs>...]` takes Handles or Document IDs, with the rules of `at-doc lint`.

Grilled with the human on 2026-11-20 and, aligned with [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md), on 2026-11-23. Amends [The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) (item 6: a fourth end state `withdrawn`; item 8: Out of scope is hand-kept with generated lines added; item 11: the Lease is renewed by `log`; the Map of a ticket is a `part-of` ref). No new term. ADR: one, "Deciding is kept apart from implementing" (the `roadmap` Tool, its own store, the roles of the three Tools, 047 items 1–3), written by the step that builds the store.

The operation set of the Question stands, with `resolve` (058 item 5) and `ticket withdraw` (item 6) added.

1. **Document Types and Handles**: `roadmap` (the Map, `MAP-NNNN`) and `ticket` (`TICKET-NNNN`), both `x-owner: at-roadmap` (058 item 4).
2. **Layout**: as `docs/<type>/`: `roadmap/map/MAP-0001-<slug>.md`, `roadmap/ticket/TICKET-0001-<slug>.md`, index `.agent-tools/index/roadmap.json`.
3. **Ticket fields**: `kind: research | prototype | grilling | errand`; `driver: agent | human`, required for `errand` only (derived for the others, 047 item 10); `gist`, required from `resolved` on; `reason` for `out-of-scope` and `withdrawn`. Blocking is `depends-on` refs to tickets or Maps, so the generic Readiness and the graph run over refs; `amends` and `supersedes` are refs too. Order in the frontier is the creation order of the Handle; there is no order field.
4. **The Map of a ticket** is a ref with the rel `part-of` (a Type Extension of `ticket`, `x-rels`, target `roadmap` only), in the usual form `{id, rel, handle}`: exactly one per ticket and always the first entry of `refs`. `ticket create` and `ticket update` write it first; `lint` reports a ticket whose first ref is not its only `part-of` ref. `ticket update` may change it only while the ticket is `open` and unclaimed. A `depends-on` edge to a ticket of another Map stays allowed (chained Roadmaps, 047 item 12).
5. **Cycles**: `ticket create --blocked-by` and `ticket update` refuse a blocking edge that would close a cycle over tickets and Maps (exit 5 `rejected`, as `at-task` does); a Map counts as closed only once `reached`, so a cycle through a Map is a deadlock too.
6. **Map lifecycle and body**: `active` → `reached`, only through `reach`. The body has `## Destination`, `## Notes`, `## Not yet specified` and `## Out of scope`, kept by hand through `update --revision`; `show` generates `## Decisions so far` (title, `gist`, link of each resolved ticket) and appends to Out of scope one line per ruled-out ticket (its `gist` or `reason`, link). Neither is stored. The Map has a `## History`; `log` takes a Map as well as a ticket.
7. **Ticket body**: `## Question` at `ticket create`; `## Resolution`, written by `resolve`, frozen afterwards; `## History`, appended by the commands and by `log`.
8. **Ticket lifecycle**: `open` → `claimed` → `resolved` | `out-of-scope` (`rule-out`) | `withdrawn` (`ticket withdraw`, from `open` only, with a `reason`: a ticket a decision has made obsolete; it leaves the frontier and appears neither in Decisions so far nor in Out of scope). `ticket update` may change the title and the Question of an `open`, unclaimed ticket. Handles are never removed.
9. **`StorePolicy`** (058 item 1): Tool-owned fields `status`, `run`, `lease-until`, `attempts`, `claimed`, `resolved`, `gist`, `reason`. Frozen: a ticket in `resolved`, `out-of-scope` or `withdrawn`, a Map in `reached` (fog left after `reach` goes into a new Map). Extra `lint` rules: `gist` from `resolved` on, `reason` for `out-of-scope` and `withdrawn`, `driver` for `errand` only, the `part-of` ref of item 4.
10. **`frontier`**: the takeable tickets as JSON, in order, each with `handle`, `title`, `kind`, `driver` and the resolved tickets that blocked it (`handle`, `gist`); `--format md` for the human. `graph` is the human's view only.
11. **Stops** of `frontier` and `next --claim`, reusing the shared exit codes: 14 `busy` when nothing is takeable but tickets are claimed or blocked by claimed ones; 10 `waiting-for-human` when nothing is open and the Map is not `reached`; 11 `done` when the Map is `reached`.
12. **Graph classes** (058 item 1): `open`, `frontier` (open, unblocked, unclaimed), `claimed`, `resolved`, `out-of-scope`, `withdrawn`, and `reached` for Maps; an open ticket off the frontier is blocked, without a class of its own.
13. **Lease**: configured per kind (`roadmap.lease-minutes`, with overrides per kind): `grilling` and `prototype` 240 minutes, `research` and `errand` 120. `log` renews the Lease to now plus the length of the ticket's kind (058 item 3), so a long session with the human keeps its claim by logging each round.
14. **Refusals**: a second claim in one Run, `research` excepted: 409, exit 4 `conflict`. `reach` by an Agent is refused as `approve` is.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/059-the-roadmap-contract.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.616106300Z r1 agent:author — imported
