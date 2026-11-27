---
id: TICKET-01M8EGSPYGBQKFQ089X810NDTJ
handle: TICKET-0082
type: ticket
title: Detailing references across stores
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
    rel: depends-on
    handle: TICKET-0058
  - id: TICKET-01M8EGSPY7249KFFQG432YJ9MK
    rel: amends
    handle: TICKET-0029
  - id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
    rel: amends
    handle: TICKET-0058
kind: grilling
gist: 'T-0037: `x-owner` names the store''s Executable (Frontends stay in `Scope`),
  checked against the `ToolModule`s on the class path, Workspace types only `at-doc`;
  `resolve` is a leaf (`x-leaf`) taking positional refs, which may be re-entered (ADR
  0006 superseded, the human starting it); `References` resolves own refs locally,
  others once per owner; every resolving ref carries `handle`; a Handle in `id` no
  longer warns; lint gets an info; only `reindex` fills `handle` into the index; only
  `refs` are checked.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Detailing references across stores

## Question

Detailing T-0037, which resolves refs across stores as [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) items 4–8 decide. Today no type names an owner; `doc`'s `Scope.OTHER_TOOLS` hard-codes the types of `at-task` and `run`; `Checks`, `Drafts` and `Imports` resolve only refs into the doc store and check the others by form; `DocumentStore` normalises a Handle in `id` only when it is in its own index and warns about it in `lint`; `DocumentIssue` knows only errors and warnings; the doc store makes a directory for every type, `task`'s and `run` included. And [ADR 0006](../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md) refuses a call into an Executable already in the chain, while `at-task finish` calls `at-doc lint`, whose check of a Finding's ref to its Task would call `at-task resolve`. Open: what an owner names, what "installed" means, Workspace types, re-entry, refs into the caller's own store, the form of `resolve`, which refs carry `handle`, the existing Handle warning, the Stub Owner's answer, the info severity, when `reindex` fills `handle`, what `lint` checks, the tests and the outputs.

## Resolution

> Amended by [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): `resolve` also answers `revision` and `content-revision` (item 6); a `reviews` ref or a ref to a draft carries a pin, `{id, rel, handle, revision}` (item 7); `lint` warns about a stale pin of an open Document (item 12).

Grilled with the human on 2026-11-24. Amends [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) (item 5: `resolve` takes its refs as a positional query array; a leaf may be re-entered; refs into the caller's own store resolve locally; item 7: every resolving ref carries `handle`; item 8: a Handle in `id` no longer warns) and [Checking Documents](TICKET-0029-checking-documents.md) (its "Not decided" note on Workspace types is settled by item 3 below). One Task, as [Detailing P2b](TICKET-0076-detailing-p2b.md) item 14 has it. New term in `CONTEXT.md`: Leaf operation, written by T-0037. ADRs: the one of 058, and a successor of ADR 0006 with the leaf exception, both written by T-0037 after the code is green and submitted before its `finish`.

1. **An owner is a store**: `x-owner` names the Executable of the store that keeps the type and answers for it: `at-doc` for `spec`, `adr`, `analysis`, `brief`, `transformation-plan`, `finding` and `review-report`; `at-task` for `task`, `group`, `set` and `loop`; `at-prompt-runner` for `run`. Frontends are presentation within the doc Tool and stay in `Scope` (`SPEC`, `REVIEW`); only `Scope.OTHER_TOOLS` goes, as [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md) and [Detailing the human Frontends](TICKET-0065-detailing-the-human-frontends.md) item 8 already have it. Deriving Frontends from the schemas would be a separate extension and a ticket of its own.
2. **Installed**: an Executable declared by a `ToolModule` on the class path, the lookup `LocalCalls` uses. `LoadTypes` gets that set and refuses a type whose owner is not in it. Every Tool that loads types gets `prompt-runner` as a test dependency; `doc` keeps `FakeTaskModule` for `at-task`. An assembly test checks that `dist/lib` holds the owner of every built-in type.
3. **Workspace types**: a Workspace type may name only `at-doc`, or leave `x-owner` out; any other owner is refused on load ("only at-doc stores Workspace types") until a Tool declares that it takes Workspace types. A Type Extension carries no `x-owner` and takes its base type's.
4. **Leaf operations**: an operation marked `x-leaf: true` in its contract calls no Tool: its `InvocationContext` refuses `call` (internal error), whether it runs from the CLI or is called in-process. `LocalCalls` lets a call into a leaf through even when its Executable is already in the chain, since a leaf cannot lengthen it; a call into anything else in the chain is still refused. `resolve` is a leaf. ADR 0006 is superseded by a copy that keeps its text and adds this exception; the new ADR `depends-on` the copy. `supersede` is a human command, so the Agent asks for it with `at-task blocker add` when it reaches the ADRs; once the human has run `at-doc supersede ADR-0006`, the Agent edits the draft, revises and submits it.
5. **Refs into the caller's own store**: `References` takes the calling Tool's own resolver and the set of its Executables; refs whose owner is one of them resolve locally from the Tool's own index, without a call. The others are grouped by owner, one `resolve` call per owner.
6. **`resolve` takes positionals**: `refs` is a query array with `x-cli-rest` (`at-doc resolve T-0001 ADR-0003`), as `lint` and `validate` take theirs; `InvocationContext.call` passes it as a `List`. The answer is `{results: [...]}`, one entry per ref in the order given: `{ref, id, handle, type, title, status}`, `{ref, missing: true}` or, from the Stub Owner, `{ref, id, type, stub: true}`.
7. **`handle` on every resolving ref**: a ref that resolves is written `{id, rel, handle[, name]}`, given by Handle or by Document ID; an unknown target is refused. Refs to a Stub Owner's types and the refs of frozen Documents stay as written.
8. **A Handle in `id` is valid**: the warning "… by Handle; the next write replaces it by its Document ID." goes. `lint` warns only when a stored `handle` no longer names the ref's target.
9. **The Stub Owner's answer**: `at-prompt-runner resolve` answers `{ref, id: <the ref as given>, type: run, stub: true}` for a ref with the prefix `RUN` in the form of a Handle or Document ID, and `{ref, missing: true}` for anything else. The writer keeps such a ref as given, without `handle`; `lint` reports an info.
10. **Info**: `DocumentIssue.Severity` gets `INFO`. Reports count `infos` beside `errors` and `warnings`; an info never changes the exit code. `task`'s port record `Issue` stays (`isError`).
11. **`reindex` fills `handle`**: only an explicit `reindex` fills a missing `handle` into the index, with one `resolve` per owner; the lazy refresh of the index on reads calls no Tool and takes `handle` only from the file. Files are never rewritten for it.
12. **What `lint` checks**: `refs` only, in every store, through the common lint and `References`: a missing target is an error, a stale `handle` a warning, a Stub Owner's answer the info "resolved by a Stub Owner". `inputs` and `outputs` of Tasks are not checked.
13. **Tests**: in `common`, `TypeRegistryTest` (`owner`, the default `at-doc`, a Type Extension's owner, a missing owner refused, a Workspace type with another owner refused), `ReferencesTest` (grouped by owner, one call per owner, own refs local, missing, stub), `LocalCallsTest` (a leaf re-entered, a non-leaf still refused, a leaf's `call` refused) and the store's `lint` (error, warning, info, a Handle in `id` clean). Through `CliHarness`: `at-doc resolve` and `at-task resolve` (found, missing, a mixed batch, `--format md`); `at-prompt-runner resolve` (stub, wrong prefix); `at-doc lint` with a ref to a missing Task (error) and to a Run (info); `at-doc create --ref derives-from=T-0001` writing `{id, rel, handle}` and refusing an unknown Task; `reindex` filling `handle` into the index while the file stays byte for byte; the chain `at-task finish` → `at-doc lint` → `at-task resolve` green. In the assembly, the owners of the built-in types in `dist/lib`. `BuiltInTypesTest` gets `x-owner` per type. Existing tests change only where this ticket changes behaviour (`ScopeTest`, the Handle warning, …), each named in the finish summary.
14. **Outputs of T-0037**: `References.java`; `tools/prompt-runner/src/main/resources/openapi.yaml`; `types/run.schema.json`; the two ADRs, each `derives-from` the Task; `tools/CLAUDE.md` (adding a Tool: `prompt-runner` as a test dependency; leaf calls in "One Tool calling another"; `References` in `common`); `CONTEXT.md` (Leaf operation; `resolve` in the Stub Owner's entry); the `prompt-runner` row of the Tools table in `architecture/README.md` ("Stub Owner of `run` since P2b, built in P3").

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/082-detailing-references-across-stores.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
