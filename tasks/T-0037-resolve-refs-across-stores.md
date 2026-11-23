---
id: T-01M841PEEBKY3TWK0J8TB8SQZK
handle: T-0037
type: task
title: Resolve refs across stores
status: open
revision: 1
created: 2026-11-23T11:12:11.747574100Z
updated: 2026-11-23T11:12:11.747574100Z
author: agent:meta
refs:
  - id: T-01M841PC8JHXZGB71XZ7NQDSMH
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
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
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
Resolve references across stores through the owning Executable, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 4-8 decide (input `decision`), reversing item 2 of [Checking Documents](architecture/roadmap/tickets/029-checking-documents.md) (input `checks`):

- `x-owner: <Executable>` in each type's schema in `types/` (`at-doc`, `at-task`, and `at-prompt-runner` for `run`); built-in types must carry it, a Workspace type without it belongs to `at-doc`, a Type Extension takes its base type's owner. The `TypeRegistry` answers `owner(type)` and refuses on load a type whose owner is not installed; each store scans, creates and numbers only the types it owns, and the doc Tool's `Scope` reads `x-owner` instead of `Scope.OTHER_TOOLS`.
- A batch operation `resolve` in the contracts of `at-doc` and `at-task` (body `refs`, a list of Handles or Document IDs; per ref `id`, `handle`, `type`, `title`, `status`, or `missing`). It reads only its own index and calls no other Tool.
- The Stub Owner `at-prompt-runner`: a module `tools/prompt-runner/` whose contract offers only `resolve`, echoing each ref with its form checked and `stub: true`.
- A `References` port in `common` that groups refs by owner and calls `resolve` once per owner through `InvocationContext.call`; it replaces the three unresolved-ref checks in `doc` (`Checks`, `Drafts`, `Imports`).
- Refs given with a Handle are written as `id`, `rel`, `handle`; an unknown target is refused; Handle refs are normalised on writes that happen anyway, never by a write of its own; unresolvable refs stay as written; `reindex` fills a missing `handle` into the index only, never into a file.
- `lint` in every store: a missing target is an error, a `handle` that no longer names its target a warning, a Stub Owner's answer an info ('resolved by a Stub Owner').

Write the ADR 'One Handle namespace; refs resolved across stores through the owning Tool' (covering `x-owner`, `resolve` and the Stub Owner) with `at-doc` and submit it; the human approves it.

The human runs 'Detail T-0037' before 'Work on T-0037' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15).

## History

- 2026-11-23T11:12:11.698349800Z agent:meta — created
