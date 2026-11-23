---
id: 059
title: The roadmap contract
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [47, 58]
---

## Question

[The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) fixes the model of the `roadmap` Tool. What does its `openapi.yaml` look like in detail, and what is recorded as an ADR?

The operation set agreed in the session, Agent Commands marked ★:

- **Roadmap**: `create` (the Map with Destination and Notes), `list`, `show` (the Map with its generated index), `update` (the hand-kept sections, with `--revision`), `reach` (human only).
- **Ticket**: `ticket create` (type, question, `--blocked-by`), `ticket update` (including blocking edges for the second pass), `ticket show`★.
- **Work**: `frontier`★, `next --claim`★, `claim`★, `resolve`★ (Resolution, `gist`, refs), `log`★, `release`, `recover`.
- **Scope**: `rule-out` (to `out-of-scope` with a reason; the Out of scope line is generated).
- **Checks**: `graph`, `lint` (including references into other stores), `reindex`.

**Frontier and graph serve different readers.** Wayfinder uses the frontier twice: the Agent takes "the open, unblocked, unclaimed children, first in order", and the human sees what is takeable "visually, without opening the map". `graph` is the human's view only: Mermaid has to be parsed, carries no order, draws resolved, claimed and blocked tickets alongside, and gives no stop signal. The Agent reads `frontier`. Proposed shape:

- **Output**: the takeable tickets as JSON, in order: `handle`, `title`, `type`, `driver` (HITL or AFK, per 047 item 10), and the resolved tickets that blocked it (Handle and `gist`), so the Agent sees the context the ticket rests on. `--format md` for the human, like `list`.
- **Stops**, by analogy with `at-task next` (exit 10, 11, 14): one code for "frontier empty, but tickets are still claimed or blocked" (wait); one for "nothing open, Destination not `reached`" (the human decides on `reach`, or fog graduates into new tickets); one for "Map `reached`" (nothing left). `next --claim` stops the same way.

To settle: the Document Types and their schemas (`roadmap`/Map, `ticket`), Handle prefixes, the body skeletons, the fields (`type`, `driver`, `gist`, blocking), the relation `amends`, the refusals (second claim in one Run, `reach` by an Agent), the exit code values of the stops above and whether they reuse `at-task`'s, the per-type Lease lengths, and the ADR(s) to write (the separate store and the roles of the three Tools).

## Resolution

> Amended by [Resolving refs through their owner](076-resolving-refs-through-their-owner.md): `at-roadmap` also offers `resolve`, the batch leaf operation every owning Executable has; `roadmap` and `ticket` carry `x-owner: at-roadmap` (item 1).

Grilled with the human on 2026-11-20 while detailing P2b, after [Moving shared machinery into common](058-moving-shared-machinery-into-common.md). Amends [The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) (item 6: a fourth end state `withdrawn`; item 8: Out of scope is hand-kept with generated lines added; item 11: the Lease is renewed by `log`). The import of wayfinder Markdown and the P2b Tasks are in [Detailing P2b](075-detailing-p2b.md). No new term. ADR: one, "Deciding is kept apart from implementing" (the `roadmap` Tool, its own store, the roles of the three Tools, 047 items 1–3), written by the Task that builds the store.

The operation set of the Question stands, with `ticket withdraw` added (item 6).

1. **Document Types and Handles**: `roadmap` (the Map, `MAP-NNNN`) and `ticket` (`TICKET-NNNN`), owned by the store `roadmap` (058 item 4).
2. **Layout**: as `docs/<type>/`: `roadmap/map/MAP-0001-<slug>.md`, `roadmap/ticket/TICKET-0001-<slug>.md`, index `.agent-tools/index/roadmap.json`.
3. **Ticket fields**: `kind: research | prototype | grilling | errand`; `driver: agent | human`, required for `errand` only (derived for the others, 047 item 10); `map`, the Handle of its Map, a required scalar; `gist`, required from `resolved` on; `reason` for `out-of-scope` and `withdrawn`. Blocking is `depends-on` refs to tickets or Maps, so the generic Readiness and the graph run over refs; `amends` and `supersedes` are refs too. Order in the frontier is the creation order of the Handle; there is no order field.
4. **Map lifecycle and body**: `active` → `reached`, only through `reach`. The body has `## Destination`, `## Notes`, `## Not yet specified` and `## Out of scope`, kept by hand through `update --revision`; `show` generates `## Decisions so far` (title, `gist`, link of each resolved ticket) and appends to Out of scope one line per ruled-out ticket (its `gist` or `reason`, link). Neither is stored. The Map has a `## History`; `log` takes a Map as well as a ticket.
5. **Ticket body**: `## Question` at `ticket create`; `## Resolution`, written by `resolve`, frozen afterwards; `## History`, appended by the commands and by `log`.
6. **Ticket lifecycle**: `open` → `claimed` → `resolved` | `out-of-scope` (`rule-out`) | `withdrawn` (`ticket withdraw`, from `open` only, with a `reason`: a ticket a decision has made obsolete; it leaves the frontier and appears neither in Decisions so far nor in Out of scope). `ticket update` may change the title and the Question of an `open`, unclaimed ticket. Handles are never removed.
7. **Stops** of `frontier` and `next --claim`, reusing the shared exit codes: 14 `busy` when nothing is takeable but tickets are claimed or blocked by claimed ones; 10 `waiting-for-human` when nothing is open and the Map is not `reached`; 11 `done` when the Map is `reached`.
8. **Lease**: configured per kind (`roadmap.lease-minutes`, with overrides per kind): `grilling` and `prototype` 240 minutes, `research` and `errand` 120. `log` renews the Lease to now plus the length of the ticket's kind (058 item 2), so a long session with the human keeps its claim by logging each round.
9. **Refusals**: a second claim in one Run, `research` excepted: 409, exit 4 `conflict`. `reach` by an Agent is refused as `approve` is.
