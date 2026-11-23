---
id: 058
title: Moving shared machinery into common
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [47]
---

## Question

[The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) (item 3) has the `roadmap` Tool reuse what `task` and `doc` already do, without importing their code ([ADR 0006](../../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)). What exactly moves into `common`, behind which ports, and in what order, so that `task` and `doc` keep passing their tests at every step?

Candidates: the generic Document store (files, index, revisions, Handles, refs, `lint` of refs), derived states and readiness (`Readiness`, `ReadModel.derived`, dependency checks), Run and Lease (`start`, `release`, `recover`), the graph (`GraphStyles` is already there) and cross-store reference resolution through contracts (047, item 7). To settle as well: whether the one Handle namespace per Workspace needs a shared registry of prefixes across stores, and how `lint` in one store checks a Handle of another.

## Resolution

> Amended by [Resolving refs through their owner](076-resolving-refs-through-their-owner.md): `x-owner: <Executable>` replaces `x-store` (item 4); `References` calls a batch leaf operation `resolve` once per owner instead of `show` (item 5); `reindex` fills `handle` into the index only, and `lint` warns on a stale `handle` (item 7); the type `run` is owned by the Stub Owner `at-prompt-runner`, whose answers `lint` reports as an info, replacing the warning for an absent owner (item 8).

Grilled with the human on 2026-11-20 while detailing P2b. Amends [Checking Documents](029-checking-documents.md) (item 2: refs to other Tools' types are resolved, no longer checked by form only; the open point on which Executable writes a Workspace type is settled by item 4). Details of the P2b Tasks are in [Detailing P2b](075-detailing-p2b.md). No new term. ADR: one, "One Handle namespace; refs resolved across stores through the owning Tool", written by the Task of item 3.

Much is already in `common`: the generic Document store (`DocumentStore`, `DocumentCodec`, the index, Handles, `TypeRegistry` with Type Extensions), filters, output fields, the `Renderer`, the graph primitives (`common.domain.graph`) and the in-process calls (`LocalCalls`). No Tool depends on another at compile time.

1. **Readiness moves**: a generic computation of ready and blocked over blocking edges, with a per-type set of closing statuses, replaces `task`'s `Readiness` and the derivation in `TaskState`. `task` keeps its own rules (stages, attempts, review) on top.
2. **Run and Lease move**: claim with a Run, `lease-until`, expiry, `release` and `recover`, with the fields and statuses given per type, replace the Lease parts of `task`'s `Transitions` and `Recovery`. An option renews the Lease on a logged step (the roadmap Tool's `log`); `at-task` does not use it and behaves as before.
3. **Order**: one Task per move, each leaving `task` green: Readiness, then Run and Lease, then cross-store references (items 4–8). Graphs stay with their Tools: `TaskGraph` in `task`, the roadmap's own graph on `common.domain.graph`.
4. **Owner per type**: each type's schema names the store that owns it (`x-store: documents | tasks | roadmap`); a Workspace type without the key belongs to `documents`. The one `TypeRegistry` per Workspace keeps prefixes reserved Workspace-wide and answers which Tool resolves a prefix; the doc Tool's `Scope.owner` reads it instead of hard-coding the types.
5. **One port, one adapter**: `References` in `common` resolves a Handle or Document ID to `{id, type, title, status}` or "not found", through a generic adapter that calls the owning Tool's `show` with `InvocationContext.call`. Every Tool uses it when writing refs and in `lint`; no Tool needs an adapter per peer.
6. **Refs written with their Handle**: a Tool given a Handle in a ref resolves it and stores `{id: <Document ID>, rel, handle}`; `handle` is optional and informational. An unknown target is refused.
7. **No migration**: Handles are never changed or reused, so a Handle in `id` stays valid and `lint` resolves both forms in every store. A command that writes a Document's frontmatter for its own reason (`at-doc revise`, `at-task update`, `ticket update`, …) normalises its Handle refs to item 6's form on the way; nothing writes only for that, and frozen Documents stay untouched. A ref that cannot be resolved is left as written.
8. **`lint` across stores**: a missing target is an error, as within a store; a target whose owning Tool is not on the class path is a warning, "checked by form only".
