---
id: 059
title: The roadmap contract
labels: [wayfinder:grilling]
status: open
blocked_by: [47, 58]
---

## Question

[The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) fixes the model of the `roadmap` Tool. What does its `openapi.yaml` look like in detail, and what is recorded as an ADR?

The operation set agreed in the session, Agent Commands marked ★:

- **Roadmap**: `create` (the Map with Destination and Notes), `list`, `show` (the Map with its generated index), `update` (the hand-kept sections, with `--revision`), `reach` (human only).
- **Ticket**: `ticket create` (type, question, `--blocked-by`), `ticket update` (including blocking edges for the second pass), `ticket show`★.
- **Work**: `frontier`★, `next --claim`★, `claim`★, `resolve`★ (Resolution, `gist`, refs), `log`★, `release`, `recover`.
- **Scope**: `rule-out` (to `out-of-scope` with a reason; the Out of scope line is generated).
- **Checks**: `graph`, `lint` (including references into other stores), `reindex`, `resolve` (the batch leaf operation every owning Executable offers, per [Moving shared machinery into common](058-moving-shared-machinery-into-common.md) item 5; `roadmap` and `ticket` carry `x-owner: at-roadmap`).

**Frontier and graph serve different readers.** Wayfinder uses the frontier twice: the Agent takes "the open, unblocked, unclaimed children, first in order", and the human sees what is takeable "visually, without opening the map". `graph` is the human's view only: Mermaid has to be parsed, carries no order, draws resolved, claimed and blocked tickets alongside, and gives no stop signal. The Agent reads `frontier`. Proposed shape:

- **Output**: the takeable tickets as JSON, in order: `handle`, `title`, `type`, `driver` (HITL or AFK, per 047 item 10), and the resolved tickets that blocked it (Handle and `gist`), so the Agent sees the context the ticket rests on. `--format md` for the human, like `list`.
- **Stops**, by analogy with `at-task next` (exit 10, 11, 14): one code for "frontier empty, but tickets are still claimed or blocked" (wait); one for "nothing open, Destination not `reached`" (the human decides on `reach`, or fog graduates into new tickets); one for "Map `reached`" (nothing left). `next --claim` stops the same way.

To settle: the Document Types and their schemas (`roadmap`/Map, `ticket`), Handle prefixes, the body skeletons, the fields (`type`, `driver`, `gist`, blocking), the relation `amends`, the refusals (second claim in one Run, `reach` by an Agent), the exit code values of the stops above and whether they reuse `at-task`'s, the per-type Lease lengths, and the ADR(s) to write (the separate store and the roles of the three Tools).
