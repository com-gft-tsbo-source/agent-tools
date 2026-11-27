---
id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
handle: TICKET-0058
type: ticket
title: Moving shared machinery into common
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
  - id: TICKET-01M8EGSPY7249KFFQG432YJ9MK
    rel: amends
    handle: TICKET-0029
kind: grilling
gist: 'a neutral `DocumentStore` (`StorePolicy` per Tool, state order in `FilterType`,
  `GraphStyles` classes per Tool) and shared helpers; generic Readiness and Run/Lease
  (optional renewal on `log`) move from `task`; `x-owner: <Executable>` per type;
  every owner offers a batch leaf `resolve`, called once per owner by `References`;
  `run` is owned by the Stub Owner `at-prompt-runner`; refs written as `{id, rel,
  handle}`, no migration, `handle` filled into the index only; `lint` errs on a missing
  target across stores.'
resolved: 2026-11-27T12:48:31.615025600Z
---
# Moving shared machinery into common

## Question

[The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) (item 3) has the `roadmap` Tool reuse what `task` and `doc` already do, without importing their code ([ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)). What exactly moves into `common`, behind which ports, and in what order, so that `task` and `doc` keep passing their tests at every step?

Candidates: the generic Document store (files, index, revisions, Handles, refs, `lint` of refs), derived states and readiness (`Readiness`, `ReadModel.derived`, dependency checks), Run and Lease (`start`, `release`, `recover`), the graph (`GraphStyles` is already there) and cross-store reference resolution through contracts (047, item 7). To settle as well: whether the one Handle namespace per Workspace needs a shared registry of prefixes across stores, and how `lint` in one store checks a Handle of another.

## Resolution

> Amended by [Detailing references across stores](TICKET-0082-detailing-references-across-stores.md): item 5: `resolve` takes its refs as a positional query array and is a leaf (`x-leaf`), which may be called while its Executable is already in the chain, so ADR 0006 is superseded; refs into the caller's own store resolve locally; item 7: every ref that resolves carries `handle`, given by Handle or Document ID; item 8: a Handle in `id` no longer warns; an info severity with its own count.

> Amended by [Detailing Run and Lease in common](TICKET-0081-detailing-run-and-lease-in-common.md): item 3: the Lease is a pure class over the frontmatter with `Fields(claimedStatus, releasedStatus, startField)` per type; reading, writing, History and the Blocker stay with each Tool; the renewal is a method `renew` with the length passed by the caller, not a flag.

> Amended by [Detailing Readiness in common](TICKET-0079-detailing-readiness-in-common.md): item 2: closing is a predicate `closed(node)`, built from the per-type status sets by `byStatus` or given by the Tool (`task`'s Loops); the generic part returns the open blocking targets and the cycle check, `task`'s class becomes `TaskReadiness`.

> Amended by [Detailing the neutral store](TICKET-0077-detailing-the-neutral-store.md): item 1: the Task state order lives in `task` (`TaskState.KIND`), passed through `FilterType`'s existing Virtual Fields, and the graph classes reach `GraphStyles` through `ToolModule.graphClasses()`; item 9: four revision checks (`Transitions.requestReview` too) and seven copies of the type prefix of an ID or Handle (none a prefix match).

Grilled with the human on 2026-11-23, after a survey of `common`, `task` and `doc`. Amends [Checking Documents](TICKET-0029-checking-documents.md) (item 2: refs to other Tools' types are resolved through their owner, no longer checked by form only). New term in `CONTEXT.md`: Stub Owner. ADR: one, "One Handle namespace; refs resolved across stores through the owning Tool" (items 4–7), written by the step that builds them.

Much is already in `common`: the generic Document store (`DocumentStore`, `DocumentCodec`, the index, Handles, Document IDs, the one `TypeRegistry` with Type Extensions, which already rejects a duplicate prefix Workspace-wide), filters, output fields, Print Templates, the graph primitives and the in-process calls (`LocalCalls`). No Tool depends on another at compile time. What is missing is a store that names no Tool, an owner per type, references across stores, and the parts of readiness and Run and Lease that `roadmap` would otherwise copy.

1. **A neutral store**: each Tool hands `DocumentStore` a `StorePolicy` naming its Tool-owned fields, when a Document is frozen and its extra `lint` rules; `TOOL_FIELDS`, the `status == draft` check in `lint` and its `finding` branch move to `doc`. The order of states is a parameter of `FilterType`; `FieldKind.STATE` no longer lists the Task states. `GraphStyles` keeps the mechanism and the shared classes (missing, stub); each Tool brings its own classes. Graph assembly stays with each Tool.
2. **Readiness moves**: a generic computation of ready and blocked over blocking edges, with a per-type set of closing statuses, replaces `task`'s `Readiness` and the derivation in `ReadModel`; `task` keeps its own rules (Groups, Sets and Loops, inputs, outputs, Blockers) on top. Blocking edges never cross stores (`depends-on` among Tasks, blocking among tickets and Maps; implementation feeds back through Blockers, [The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) item 15), so each store rejects its own dependency cycles on write, as `task` already does; across stores only status is asked, through item 5.
3. **Run and Lease move**: claim with a Run, `lease-until`, expiry, `release` with the outcome `aborted` or `failed`, attempts and `recover`, with the fields and statuses given per type, replace the Lease parts of `task`'s `Transitions` and `Recovery`. Each Tool keeps its consequences (`task` raises a Blocker above the attempts limit). An option renews the Lease on a logged step, for `roadmap`'s `log`; `at-task` does not use it and behaves as before.
4. **Owner per type**: each type's schema names the Executable that owns it, `x-owner: at-doc | at-task | at-roadmap | …`. Built-in types must carry it; a Workspace type without it belongs to `at-doc`; a Type Extension takes the owner of its base type. The `TypeRegistry` answers `owner(type)` and refuses, on load, a type whose owner is not installed. Each Tool's store scans, creates and numbers exactly the types it owns; `doc`'s `Scope` is derived from `x-owner` instead of `Scope.OTHER_TOOLS`. The one registry keeps prefixes reserved Workspace-wide, so no separate registry of prefixes is needed.
5. **`resolve`**: every Executable that owns types offers a batch operation `resolve` (body `{refs: [...]}`, each a Handle or Document ID), answering per ref `{ref, id, handle, type, title, status}`, `{ref, missing: true}` or, from a Stub Owner, `{ref, id, type, stub: true}`. It reads only its own index and never calls another Tool, so a chain of calls cannot loop ([ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md) refuses re-entry anyway). A `References` port in `common` groups refs by owner and calls `resolve` once per owner through `InvocationContext.call`; it replaces `doc`'s three unresolved-ref checks (`Checks`, `Drafts`, `Imports`).
6. **Stub Owner**: `run.schema.json` gets `x-owner: at-prompt-runner`. `tools/prompt-runner/` starts in P2b as a module whose `openapi.yaml` offers only `resolve`, echoing each ref with its form checked; P3 builds the Tool on it.
7. **Refs written with their Handle**: a Tool given a Handle in a ref resolves it and stores `{id: <Document ID>, rel, handle}`; `handle` is optional and informational; an unknown target is refused. No migration: Handles are never changed or reused, so a Handle in `id` stays valid. A command that writes a Document's frontmatter for its own reason normalises its Handle refs on the way; nothing writes only for that, frozen Documents stay untouched, and `reindex` fills a missing `handle` into the index only, never into a file.
8. **`lint` across stores**: a missing target is an error, as within a store; a `handle` that no longer names its target is a warning; a Stub Owner's answer is an info, "resolved by a Stub Owner".
9. **Shared helpers**: the revision check (three copies), `author()`, the request helpers `revision` and `strings`, and "prefix of an ID or Handle" (five copies) move into `common`. `filterHelp` stays with each Tool.
10. **Order**, each step leaving `mvn verify` green with the CLI tests of `task` and `doc` unchanged, new code in `common` unit-tested there: the neutral store and the shared helpers (items 1, 9); Readiness (item 2); Run and Lease (item 3); references across stores (items 4–8) with the ADR.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.616106300Z r1 agent:author — imported
