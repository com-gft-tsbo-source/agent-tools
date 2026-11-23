---
id: T-01M7WX4JB2QN9ZQEYFW6327GBE
handle: T-0037
type: task
title: Build the roadmap store
status: open
revision: 2
created: 2026-11-20T16:37:50.581429200Z
updated: 2026-11-23T08:51:27.476640700Z
author: agent:meta
refs:
  - id: T-01M7WX4GCGXR0MZTHAJ92DD099
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: roadmap
    glob: architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md
  - name: common
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: owners
    glob: architecture/roadmap/tickets/076-resolving-refs-through-their-owner.md
  - name: detail
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: executables-adr
    id: ADR-0005
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: types/roadmap.schema.json
  - path: types/ticket.schema.json
  - type: adr
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Create the `roadmap` Tool in `tools/roadmap/` with the Executable `at-roadmap` and its store, as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 1-5 decide (input `decision`), on the model of [The Build Roadmap as Documents](architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md) (input `roadmap`):

- Document Types `roadmap` (`MAP-`) and `ticket` (`TICKET-`) with schemas and body skeletons, owned by `at-roadmap` (`x-owner`, [Resolving refs through their owner](architecture/roadmap/tickets/076-resolving-refs-through-their-owner.md) item 1, input `owners`), files under `roadmap/<type>/`, index `roadmap`, with a `StorePolicy` of its own (076 item 5).
- `create`, `list`, `show` (with Decisions so far and the ruled-out lines generated, never stored), `update --revision`, `ticket create`, `ticket update` (title and Question only while open and unclaimed; blocking edges), `ticket show`, `resolve` (the batch leaf operation of 076 item 2), `lint` (refs across stores through `References`), `reindex`.
- A Tool never imports another Tool's code: reuse the store, Readiness and `References` from `common`.

Write the ADR "Deciding is kept apart from implementing" (the separate store and the roles of the three Tools, 047 items 1-3) with `at-doc` and submit it. Add the `roadmap` Tool with `at-roadmap` to the Tools table of `architecture/README.md` (P2 review finding 17).

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15): the `openapi.yaml` operations in detail, the schemas and the tests.

## History

- 2026-11-20T16:37:50.559763800Z agent:meta — created
- 2026-11-23T08:51:27.475639800Z agent:meta — updated description, inputs
