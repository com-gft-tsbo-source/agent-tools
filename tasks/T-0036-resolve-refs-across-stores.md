---
id: T-01M7WX4GCGXR0MZTHAJ92DD099
handle: T-0036
type: task
title: Resolve refs across stores
status: open
revision: 1
created: 2026-11-20T16:37:48.581999400Z
updated: 2026-11-20T16:37:48.581999400Z
author: agent:meta
refs:
  - id: T-01M7WX4ECA0FVKTNES5FZ0EBYG
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: checks
    glob: architecture/roadmap/tickets/029-checking-documents.md
  - name: detail
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: calls-adr
    id: ADR-0006
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/References.java
  - type: adr
rework: 0
attempts: 0
blockers: []
---
Resolve references across stores through the owning Tool, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 4-8 decide (input `decision`), reversing item 2 of [Checking Documents](architecture/roadmap/tickets/029-checking-documents.md) (input `checks`):

- `x-store: documents | tasks | roadmap` in each type's schema in `types/`; a Workspace type without it belongs to `documents`; the `TypeRegistry` answers the owner of a prefix, and the doc Tool's `Scope` reads it instead of hard-coding.
- A `References` port in `common` (Handle or Document ID to `{id, type, title, status}` or not found) with one generic adapter calling the owner's `show` through `InvocationContext.call`.
- Refs given with a Handle are written as `{id, rel, handle}`; an unknown target is refused; Handle refs are normalised on writes that happen anyway, never by a write of its own; unresolvable refs stay as written.
- `lint` in every store: a missing target is an error, an absent owning Tool a warning ("checked by form only").

Write the ADR "One Handle namespace; refs resolved across stores through the owning Tool" with `at-doc` and submit it; the human approves it.

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15).

## History

- 2026-11-20T16:37:48.546297900Z agent:meta — created
