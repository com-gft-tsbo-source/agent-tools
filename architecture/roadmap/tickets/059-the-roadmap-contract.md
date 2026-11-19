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
- **Checks**: `graph`, `lint` (including references into other stores), `reindex`.

To settle: the Document Types and their schemas (`roadmap`/Map, `ticket`), Handle prefixes, the body skeletons, the fields (`type`, `driver`, `gist`, blocking), the relation `amends`, the refusals (second claim in one Run, `reach` by an Agent), exit codes of `frontier` and `next` when nothing is takeable, the per-type Lease lengths, and the ADR(s) to write (the separate store and the roles of the three Tools).
