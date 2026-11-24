---
id: T-01M841PEEBKY3TWK0J8TB8SQZK
handle: T-0037
type: task
title: Resolve refs across stores
status: done
revision: 8
created: 2026-11-23T11:12:11.747574100Z
updated: 2026-11-24T12:55:13.058101500Z
author: agent:meta
refs:
  - id: T-01M841PC8JHXZGB71XZ7NQDSMH
    rel: depends-on
    handle: T-0036
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: detail-refs
    glob: architecture/roadmap/tickets/082-detailing-references-across-stores.md
  - name: checks
    glob: architecture/roadmap/tickets/029-checking-documents.md
  - name: frontends
    glob: architecture/roadmap/tickets/054-expressive-executables-for-humans.md
  - name: detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: calls-adr
    id: ADR-0006
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/port/References.java
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: types/run.schema.json
  - path: tools/CLAUDE.md
  - path: CONTEXT.md
  - path: architecture/README.md
  - type: adr
rework: 0
attempts: 0
blockers:
  - id: B1
    question: Please run 'dist/bin/at-doc supersede ADR-0006 --revision 1' (supersede
      is a human command). It starts the draft of ADR-0006's successor; I then add
      the leaf exception (082 item 4), revise and submit it, point ADR-0007's depends-on
      ref at it, submit ADR-0007 and finish T-0037. Everything else is built and mvn
      verify is green.
    raised-by: agent:coder
    raised: 2026-11-24T12:47:58.135242000Z
    answer: 'Done: at-doc supersede ADR-0006 started ADR-0008 (ADR-01M86SNBT4XJ4ANC7AAGX6F0YT),
      a draft with ADR-0006''s text.'
    resolved-by: human:tsbo
    resolved: 2026-11-24T12:50:23.366977000Z
---
Resolve references across stores through the owning Executable, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 4-8 decide (input `decision`) and [Detailing references across stores](architecture/roadmap/tickets/082-detailing-references-across-stores.md) details (input `detail-refs`, its items are the rules where they amend 058). It reverses item 2 of [Checking Documents](architecture/roadmap/tickets/029-checking-documents.md) (input `checks`). The doc Tool's Frontends are decided in [Expressive Executables for humans](architecture/roadmap/tickets/054-expressive-executables-for-humans.md) (input `frontends`); in-process calls in ADR-0006 (input `calls-adr`). Unlike T-0034 to T-0036 this is not a pure refactor: behaviour changes where 082 says so, and nowhere else.

What to build:

- **Owners** (058 item 4; 082 items 1-3): `x-owner` in every built-in schema in `types/`: `at-doc` for `spec`, `adr`, `analysis`, `brief`, `transformation-plan`, `finding`, `review-report`; `at-task` for `task`, `group`, `set`, `loop`; `at-prompt-runner` for `run`. `TypeRegistry` keeps the owner on `DocumentType` and answers `owner(type)`; a built-in type without `x-owner` is refused, a Workspace type without it belongs to `at-doc`, a Workspace type naming another owner is refused ("only at-doc stores Workspace types"), a Type Extension carries no `x-owner` and takes its base type's. `LoadTypes` gets the set of installed Executables (those declared by the `ToolModule`s on the class path, the lookup `LocalCalls` uses) and refuses a type whose owner is not in it. Each store scans, creates and numbers only the types its Tool owns: the doc store makes `docs/<type>` only for at-doc's types and indexes no file of another owner's type. `Scope.OTHER_TOOLS` goes; `Scope.stored` and `Scope.writers` read the owner; the Frontends `SPEC` and `REVIEW` stay as they are.
- **Leaf operations** (082 item 4): a contract marker `x-leaf: true` on an operation. A leaf's `InvocationContext` refuses `call` (internal error), from the CLI and in-process. `LocalCalls` lets a call into a leaf through even when its Executable is already in the chain; a call into any other operation in the chain is still refused as today.
- **`resolve`** (058 item 5; 082 items 6, 9): a leaf operation in the contracts of `at-doc` and `at-task`, `refs` a required query array with `x-cli-rest` (`at-doc resolve T-0001 ADR-0003`). It reads only its own index and answers `results`, one entry per ref in the order given: `ref`, `id`, `handle`, `type`, `title`, `status`, or `ref` and `missing: true`.
- **The Stub Owner** (058 item 6; 082 item 9): a new Tool module `tools/prompt-runner/` (Executable `at-prompt-runner`, registered as `tools/CLAUDE.md` describes for a new Tool, in the assembly too) whose `openapi.yaml` offers only `resolve`: for a ref with the prefix `RUN` in the form of a Handle or Document ID it answers `ref`, `id` (the ref as given), `type: run`, `stub: true`; for anything else `ref` and `missing: true`.
- **`References`** (058 item 5; 082 item 5): a port `common.port.References` and its implementation, built with the calling Tool's own resolver and the set of its Executables. Refs whose owner is one of them resolve locally from the own index; the others are grouped by owner, one `resolve` per owner through `InvocationContext.call`. It replaces the three unresolved-ref checks in `doc` (`Checks.unresolvedRefs`, `Drafts.create`, `Imports.refs`; refs among the files of one import still resolve through the stand-in entries), and `task` uses it too.
- **Writing refs** (058 item 7; 082 item 7): a ref that resolves is written `id` (the Document ID), `rel`, `handle`, then `name` if any, whether it was given by Handle or by Document ID; an unknown target is refused. Refs to a Stub Owner's types stay as given, without `handle`. Refs are normalised on writes that happen anyway (in `DocumentStore`'s write path, now across stores), never by a write of their own; frozen Documents stay untouched. The ref schema in `types/document.schema.json` gets the optional, informational `handle`.
- **The index** (082 item 11): only an explicit `reindex` fills a missing `handle` into the index, with one `resolve` per owner; the lazy refresh on reads calls no Tool. Files are never rewritten for it.
- **`lint`** (058 item 8; 082 items 8, 10, 12): `DocumentIssue.Severity` gets `INFO`. In every store the common lint checks `refs` through `References`: a missing target is an error, a stored `handle` that no longer names the target a warning, a Stub Owner's answer the info "resolved by a Stub Owner". The warning about a Handle in `id` goes; a Handle in `id` lints clean. Reports count `infos` beside `errors` and `warnings` (doc's `Checks.report`, `task`'s `ReadModel.lint`, the `Issues` response in the contracts); an info never changes the exit code. `inputs` and `outputs` of Tasks are not checked.
- **Documentation** (082 item 14): `tools/CLAUDE.md` (adding a Tool: add `prompt-runner` as a test dependency of every Tool that loads types; `x-leaf` and re-entry under "One Tool calling another"; `References` in `common`'s `port` line); `CONTEXT.md` (new term "Leaf operation"; the Stub Owner entry names `resolve`); in `architecture/README.md` the `prompt-runner` row of the Tools table says "Stub Owner of `run` since P2b, built in P3".

Tests (082 item 13), test-first: in `common`, `TypeRegistryTest` (`owner`, the default `at-doc`, a Type Extension's owner, a missing owner refused, a Workspace type with another owner refused), `ReferencesTest` (grouped by owner, one call per owner, own refs local, missing, stub), `LocalCallsTest` (a leaf re-entered, a non-leaf still refused, a leaf's `call` refused) and the store's `lint` (error, warning, info, a Handle in `id` clean); `BuiltInTypesTest` checks `x-owner` per type. Through `CliHarness`: `at-doc resolve` and `at-task resolve` (found, missing, a mixed batch, `--format md`); `at-prompt-runner resolve` (stub, wrong prefix); `at-doc lint` with a ref to a missing Task (error) and to a Run (info); `at-doc create --ref derives-from=T-0001` writing `id`, `rel`, `handle` and refusing an unknown Task; `reindex` filling `handle` into the index while the file stays byte for byte; the chain `at-task finish` to `at-doc lint` to `at-task resolve` green. In the assembly: the owner of every built-in type is in `dist/lib`. Every Tool that loads types gets `prompt-runner` as a test dependency; `doc` keeps `FakeTaskModule` for `at-task` and gives its contract `resolve`. Existing tests change only where 082 changes behaviour (`ScopeTest`, the Handle warning, ...); name each such change in the finish summary.

The ADRs, after the code is green, written through `at-doc` as `architecture/CLAUDE.md` describes, each with a `derives-from` ref to this Task (the output `adr` checks for one, both are expected): (1) 'One Handle namespace; refs resolved across stores through the owning Tool', covering `x-owner`, `resolve`, `References` and the Stub Owner, with a `depends-on` ref to (2); (2) the successor of ADR-0006: its text kept, with the leaf exception added (082 item 4). `supersede` is a human command: when you reach the ADRs, ask with `at-task blocker add` for `at-doc supersede ADR-0006`; once the human has run it, edit the new draft, `revise` and `submit` it. Submit both before `finish`; the human approves them.

The human runs 'Detail T-0037' before 'Work on T-0037' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15); this is that detail.

## History

- 2026-11-23T11:12:11.698349800Z agent:meta — created
- 2026-11-24T12:14:30.237807300Z agent:meta — updated description, inputs, outputs
- 2026-11-24T12:19:07.104735200Z agent:coder [open → in-progress] — started
- 2026-11-24T12:21:34.883880700Z agent:coder — Leaf operations: x-leaf in the contract model and checks; LocalCalls lets a leaf be re-entered, refuses calls from a leaf (CLI and in-process) and lists the installed executables (InvocationContext.executables); LocalCallsTest green.
- 2026-11-24T12:29:31.823881200Z agent:coder — common: x-owner per type (TypeRegistry.owner/ownedBy, refused when not installed, Workspace types only at-doc), StorePolicy.owners, References port + OwnerReferences (own local, one resolve per owner), DocumentStore resolve/normalise with handle/lint across stores (info for stubs, no Handle warning)/reindex filling handle into the index; INFO severity; x-owner in types/; tests green.
- 2026-11-24T12:39:27.951415400Z agent:coder — prompt-runner module (Stub Owner, only resolve, x-leaf) with OtherOwnersModule stand-in; doc: Scope reads owners, resolve operation, store on owned types with OwnerReferences, Drafts/Imports/Checks through References, infos in lint reports, Review Reports name their Task by the ref's handle; doc tests adapted (handle in refs, Tasks registered in FakeTaskModule) plus ReferencesCliTest; green.
- 2026-11-24T12:45:01.751474500Z agent:coder — task: owners, resolve (leaf), store with OwnerReferences; ReferencesCliTest incl. the chain finish -> at-doc lint -> at-task resolve; assembly OwnersInstalledTest; mvn verify green; at-doc lint of this repo clean (48 Documents, Handle refs to Tasks resolve).
- 2026-11-24T12:47:50.687016800Z agent:coder — Docs: tools/CLAUDE.md (owners and test deps, x-leaf, References/OwnerReferences, prompt-runner), CONTEXT.md (Leaf operation, Stub Owner's resolve), architecture/README.md (prompt-runner row, resolve). ADR-0007 'One Handle namespace; refs resolved across stores through the owning Tool' drafted and revised; it depends on ADR-0006 until its successor exists.
- 2026-11-24T12:47:58.135242000Z agent:coder [in-progress → open] — blocker raised: Please run 'dist/bin/at-doc supersede ADR-0006 --revision 1' (supersede is a human command). It starts the draft of ADR-0006's successor; I then add the leaf exception (082 item 4), revise and submit it, point ADR-0007's depends-on ref at it, submit ADR-0007 and finish T-0037. Everything else is built and mvn verify is green.
- 2026-11-24T12:50:23.366977000Z human:tsbo — blocker B1 resolved: Done: at-doc supersede ADR-0006 started ADR-0008 (ADR-01M86SNBT4XJ4ANC7AAGX6F0YT), a draft with ADR-0006's text.
- 2026-11-24T12:50:28.727090200Z agent:coder [open → in-progress] — started
- 2026-11-24T12:51:09.544217800Z agent:coder — ADR-0008 (successor of ADR-0006) gets the leaf exception and a derives-from ref; ADR-0007 depends on it; both revised, lint clean and submitted.
- 2026-11-24T12:51:12.506337800Z agent:coder [in-progress → in-review] — finished: Refs resolve across stores: x-owner per type, the leaf resolve in at-doc, at-task and the Stub Owner at-prompt-runner, References/OwnerReferences in common replacing doc's three checks, refs written as {id, rel, handle}, lint with infos, reindex filling handles into the index; ADR-0007 and ADR-0008 submitted. Beyond the outputs, review DocumentStore (normalising on every write, lint, fillHandles), LocalCalls/Cli (leaf), doc's Scope, Reviews.reviewed (reads the ref's handle), and the changed tests (handle in refs, Tasks registered in FakeTaskModule, ScopeTest, the dropped Handle warning, aReportByTaskIdIsLinkedByTheHandleItsRefCarries).; waiting for review
- 2026-11-24T12:55:13.057080400Z human:tsbo [in-review → done] — approved in REVIEW-0041
