---
id: T-01M841PGGT8Z59MJFQ5BKDBQ2G
handle: T-0038
type: task
title: Build the roadmap store
status: open
revision: 1
created: 2026-11-23T11:12:13.871831000Z
updated: 2026-11-23T11:12:13.871831000Z
author: agent:meta
refs:
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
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
  - name: detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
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
Create the `roadmap` Tool in `tools/roadmap/` with the Executable `at-roadmap` and its store, as [The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 1-9 decide (input `decision`), on the model of [The Build Roadmap as Documents](architecture/roadmap/tickets/047-the-build-roadmap-as-documents.md) (input `roadmap`):

- Document Types `roadmap` (`MAP-`) and `ticket` (`TICKET-`) with schemas and body skeletons, `x-owner: at-roadmap`, files under `roadmap/<type>/`, index `roadmap`; ticket fields `kind`, `driver`, `gist`, `reason`; Map states `active` and `reached`, ticket states as in item 8.
- The Map of a ticket as a ref with the rel `part-of` (a Type Extension of `ticket`, target `roadmap` only): exactly one, always first in `refs`, changeable only while the ticket is open and unclaimed (item 4).
- Blocking as `depends-on` refs to tickets or Maps; an edge that would close a cycle is refused with exit 5 (item 5), using the cycle check of `common`.
- Its `StorePolicy` (item 9): Tool-owned fields, frozen states, extra `lint` rules.
- `create`, `list`, `show` (with Decisions so far and the ruled-out lines generated, never stored), `update --revision`, `ticket create`, `ticket update` (title and Question only while open and unclaimed; blocking edges; the `part-of` ref), `ticket show`, `resolve` (the batch leaf operation of [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) item 5, input `common`), `lint` (refs across stores through `References`), `reindex`.
- A Tool never imports another Tool's code: reuse the store, Readiness and `References` from `common`.

Write the ADR 'Deciding is kept apart from implementing' (the separate store and the roles of the three Tools, 047 items 1-3) with `at-doc` and submit it. Add the `roadmap` Tool with `at-roadmap` to the Tools table of `architecture/README.md` (P2 review finding 17).

The human runs 'Detail T-0038' before 'Work on T-0038' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15): the `openapi.yaml` operations in detail, the schemas and the tests.

## History

- 2026-11-23T11:12:13.840818600Z agent:meta — created
