---
id: T-01M7WX4GCGXR0MZTHAJ92DD099
handle: T-0036
type: task
title: Resolve refs across stores
status: open
revision: 2
created: 2026-11-20T16:37:48.581999400Z
updated: 2026-11-23T08:51:25.204596400Z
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
  - name: amendment
    glob: architecture/roadmap/tickets/076-resolving-refs-through-their-owner.md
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
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - type: adr
rework: 0
attempts: 0
blockers: []
---
Resolve references across stores through the owning Executable, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 4-8 (input `decision`) and their amendment [Resolving refs through their owner](architecture/roadmap/tickets/076-resolving-refs-through-their-owner.md) items 1-4 (input `amendment`) decide, reversing item 2 of [Checking Documents](architecture/roadmap/tickets/029-checking-documents.md) (input `checks`):

- `x-owner: <Executable>` in each type's schema in `types/` (`at-doc`, `at-task`, `at-prompt-runner` for `run`); built-in types must carry it, a Workspace type without it belongs to `at-doc`, a Type Extension takes its base type's owner. The `TypeRegistry` answers `owner(type)` and refuses on load a type whose owner is not installed; each store scans, creates and numbers only the types it owns, and the doc Tool's `Scope` reads `x-owner` instead of hard-coding.
- A batch operation `resolve` in the contracts of `at-doc` and `at-task` (body `refs`, a list of Handles or Document IDs; per ref `id`, `handle`, `type`, `title`, `status`, or `missing`). It reads only its own index and calls no other Tool.
- The Stub Owner `at-prompt-runner`: a module `tools/prompt-runner/` whose contract offers only `resolve`, echoing each ref with its form checked and `stub: true`.
- A `References` port in `common` that groups refs by owner and calls `resolve` once per owner through `InvocationContext.call`; it replaces the three unresolved-ref checks in `doc` (`Checks`, `Drafts`, `Imports`).
- Refs given with a Handle are written as `id`, `rel`, `handle`; an unknown target is refused; Handle refs are normalised on writes that happen anyway, never by a write of its own; unresolvable refs stay as written; `reindex` fills a missing `handle` into the index only, never into a file.
- `lint` in every store: a missing target is an error, a `handle` that no longer names its target a warning, a Stub Owner's answer an info ("resolved by a Stub Owner").

Write the ADR "One Handle namespace; refs resolved across stores through the owning Tool" with `at-doc`, covering `x-owner`, `resolve` and the Stub Owner, and submit it; the human approves it.

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15).

## History

- 2026-11-20T16:37:48.546297900Z agent:meta — created
- 2026-11-23T08:51:25.204596400Z agent:meta — updated description, inputs, outputs
