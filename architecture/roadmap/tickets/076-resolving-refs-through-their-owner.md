---
id: 076
title: Resolving refs through their owner
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [58, 59, 75]
---

## Question

[Moving shared machinery into common](058-moving-shared-machinery-into-common.md) was regrilled on 2026-11-23 by a session that had not seen its resolution, against a code survey of `common`, `task` and `doc`. Which of that session's answers amend 058, and what does the shared store need beyond 058 so that `roadmap` can use it without `common` knowing the Tools?

The survey found: `DocumentStore` still carries `doc`'s rules (`TOOL_FIELDS`, frozen meaning `status == draft`, the `finding` branch in `lint`); `FieldKind.STATE` hard-codes the Task states; `GraphStyles` is one catalogue of Task and Document classes; the type → Tool map is hard-coded in `doc`'s `Scope.OTHER_TOOLS`; `run.schema.json` has no store in 058's `x-store` values; and several helpers exist two to five times (the revision check, `author()`, request helpers, "prefix of an ID or Handle", the unresolved-ref check).

## Resolution

Grilled with the human on 2026-11-23. Amends [Moving shared machinery into common](058-moving-shared-machinery-into-common.md) (items 4, 5, 7, 8) and [The roadmap contract](059-the-roadmap-contract.md) (the operation set gains `resolve`). 058 items 1–3 and 6 stand: Readiness and Run and Lease move as decided, in the order decided. New term in `CONTEXT.md`: Stub Owner. The ADR of T-0036 keeps its subject and records items 1–4 below.

1. **Owner per type**: each type's schema names the Executable that owns it, `x-owner: at-doc | at-task | at-roadmap | …`, replacing `x-store`. Built-in types must carry it; a Workspace type without it belongs to `at-doc`; a Type Extension takes the owner of its base type. The `TypeRegistry` answers `owner(type)` and refuses, on load, a type whose owner is not installed. Each Tool's store scans, creates and numbers exactly the types it owns; `doc`'s `Scope` is derived from `x-owner`. The one registry already keeps prefixes unique Workspace-wide.
2. **`resolve`**: every Executable that owns types offers a batch operation `resolve` (body `{refs: [...]}`, each a Handle or Document ID), answering per ref `{ref, id, handle, type, title, status}`, `{ref, missing: true}` or, from a Stub Owner, `{ref, id, type, stub: true}`. It reads only its own index and never calls another Tool, so a chain of calls cannot loop ([ADR 0006](../../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md) refuses re-entry anyway). The `References` port of 058 item 5 groups refs by owner and calls `resolve` once per owner through `InvocationContext.call`, instead of `show` per ref; it replaces `doc`'s three unresolved-ref checks.
3. **Stub Owner**: `run.schema.json` gets `x-owner: at-prompt-runner`. `tools/prompt-runner/` starts in P2b as a module whose `openapi.yaml` offers only `resolve`, echoing each ref with its form checked; P3 builds the Tool on it. `lint` reports a stub answer as an info, "resolved by a Stub Owner". This replaces 058 item 8's warning for an absent owner, which item 1 makes impossible.
4. **Old refs**: 058 item 7 stands; `reindex` fills a missing `handle` into the index only, never into a file. `lint` warns when a ref's `handle` no longer names its target.
5. **A neutral store**: each Tool hands `DocumentStore` a `StorePolicy` naming its Tool-owned fields, when a Document is frozen and its extra `lint` rules; `TOOL_FIELDS`, the `draft` check and the `finding` branch move to `doc`. The order of states is a parameter of `FilterType`, not `FieldKind.STATE`. `GraphStyles` keeps the mechanism and the shared classes (missing, stub); each Tool brings its own classes.
6. **Duplicates into `common`**: the revision check, `author()`, the request helpers (`revision`, `strings`) and "prefix of an ID or Handle". `filterHelp` and the graph assembly stay with their Tools; their bodies differ.
7. **Derived states**: Readiness moves as 058 item 1 decides. Blocking edges never cross stores (`depends-on` among Tasks, among tickets and Maps; implementation feeds back through Blockers, [The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) item 15), so each store rejects its own dependency cycles, as `task` already does on write; across stores only status is asked, through item 2.
8. **Where it is built**: items 5 and 6 in T-0034, before the Readiness move, as pure refactors; items 1–4 in T-0036. Every step keeps `mvn verify` green with the CLI tests of `task` and `doc` unchanged; new code in `common` gets unit tests there.
