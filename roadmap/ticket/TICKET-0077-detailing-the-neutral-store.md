---
id: TICKET-01M8EGSPYG6CSXSM0E8JBGJ4YM
handle: TICKET-0077
type: ticket
title: Detailing the neutral store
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
  - id: TICKET-01M8EGSPYGSQTGTDSNGR2RF2E3
    rel: depends-on
    handle: TICKET-0076
  - id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
    rel: amends
    handle: TICKET-0058
kind: grilling
gist: T-0034 builds `StorePolicy(toolFields, frozen, lint)` with `STORE_FIELDS`; `doc`'s
  `DocumentPolicy` (frozen unless `draft`, the Finding rule), `task`'s frozen always
  and no `draft` for Tasks; `TaskState.KIND` replaces `FieldKind.STATE`; graph classes
  per `ToolModule`, their union offered by `InvocationContext.graphClasses()`; `Revisions.require`
  (four copies), `InvocationContext.author()`, `OperationRequest.revision()`/`strings()`,
  `TypeRegistry.prefixOf`/`typeOf` (seven copies); `CONTEXT.md` gains Snapshot, Run
  Snapshot, effective schema.
resolved: 2026-11-27T12:48:31.620319000Z
---
# Detailing the neutral store

## Question

Detailing T-0034. [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) items 1 and 9 decide what moves into `common` for a neutral store and shared helpers, and [Detailing P2b](TICKET-0076-detailing-p2b.md) item 15 leaves class names, port shapes and tests to this pass. Open: the shape of `StorePolicy`, what "frozen" means for each Tool, how the state order and the graph classes reach `common` without naming a Tool, where each shared helper lives, and which meaning "Snapshot" takes in `CONTEXT.md`. A survey of the code also found the counts of 058 item 9 off.

## Resolution

Grilled with the human on 2026-11-23, after a survey of `common`, `task` and `doc`. Amends [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) (item 1: the state order lives in `task`, `FilterType` unchanged; item 9: four revision checks, seven prefix copies). New terms in `CONTEXT.md`, added by T-0034 as one of its outputs: Snapshot, Run Snapshot, effective schema. No ADR. A pure refactor: `at-task` and `at-doc` behave as before and their tests pass unchanged.

1. **`StorePolicy`**: a record `common.usecase.StorePolicy(List<String> toolFields, Predicate<Map<String, Object>> frozen, BiFunction<Stored, Boolean, List<DocumentIssue>> lint)`, the frontmatter given to `frozen`, the result of `frozen` to `lint`. `StorePolicy.STORE_FIELDS` names the fields the store itself writes: `id, handle, type, revision, created, author, status`. `DocumentStore` takes the policy as a constructor argument and uses `toolFields` where it used `TOOL_FIELDS` (`persist`, `handEdit`); `TOOL_FIELDS` is deleted.
2. **`doc`'s policy**: `doc.usecase.DocumentPolicy`, its fields `STORE_FIELDS` plus `submitted, reworked, approved, superseded` as `DocumentPolicy.TOOL_FIELDS` (also used by `Lifecycle`'s supersede copy), frozen when `status != draft`. An open successor does not count here, as today in `lint`; `Writes` keeps its own, fuller notion for `revise`, `reanchor` and hand edits.
3. **`task`'s policy**: built in `TaskModule`, fields `STORE_FIELDS` only (Tasks never carry the four lifecycle fields), frozen always, since a Task never has status `draft` and so is frozen in `lint` today. Tasks get no `draft` status: marking Tasks not yet detailed is the Preflight's job ([Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md), P3); until then the human runs "Detail T-NNNN" just before "Work on T-NNNN".
4. **The Finding branch**: the `kind-mismatch` check moves into `DocumentPolicy`'s lint rule. `DocumentStore.lint` calls the policy's rule where the branch was, after the ref checks and before stale evidence, so the order of issues stays. `FindingKinds` and `TypeRegistry.findingKinds()` stay in `common` for now, a known remnant outside "done when" 1 of P2b.
5. **State order**: `FieldKind.STATE` is deleted and the private `ranked(List<List<String>>)` becomes the public factory `FieldKind.ranked`. `task` defines the Task order as `TaskState.KIND` (domain) and `ReadModel.filterTypes` passes it as the `state` Virtual Field. `FilterType` stays as it is: its `virtuals` already carry the order. The filter tests in `common` build their own ranked kind.
6. **Graph classes**: `GraphStyles.of(Config, Map<String, String> toolClasses)` keeps the mechanism and the shared classes `stub` and `missing`, and validates `common.graph.styles.<class>` against the shared classes plus `toolClasses`. `ToolModule` gets `default Map<String, String> graphClasses()` (empty); `task` returns `TaskGraph.CLASSES` (incl. `depends-on`), `doc` `DocumentGraph.CLASSES`. The CLI adapter collects the union over all installed modules once and offers it as `InvocationContext.graphClasses()`; `TaskList` and `DocModule` call `GraphStyles.of(config, context.graphClasses())`. So a class only another Tool draws can still be configured, as today; `domain.graph` knows no `ToolModule`.
7. **Revision check**: four copies, not three: `DocumentStore.update`, `doc`'s `Writes.requireRevision`, `task`'s `Transitions.start` and `Transitions.requestReview`. One static `common.domain.document.Revisions.require(Handle handle, long current, long expected)` throws the same conflict (exit 4, `<H> is at revision <c>, not <e>; read it again.`, extension `revision`). `Writes.requireRevision` is deleted, its callers call `Revisions.require` at the same point.
8. **`author()`**: a default method `InvocationContext.author()`: `common.author`, else `human:` plus `USERNAME`, else `USER`, else `unknown`. `DocModule` and `TaskModule.settings` call it.
9. **Request helpers**: methods on `OperationRequest`: `long revision()` (the parameter `revision`) and `List<String> strings(String name)` (absent: empty; one value: a list of one). `task`'s callers switch from `strings(r.parameter(x).orElse(...))` to `r.strings(x)`. The unrelated private `PromptTemplate.strings` stays.
10. **Prefix of an ID or Handle**: seven copies, not five, none a prefix match: each takes the type prefix of a full Document ID or Handle (`DocumentStore.lint`, `TypeRegistry.checkRel`, and in `doc` `DocumentGraph.type`, `Checks` twice, `Imports`, `Drafts`). `static Optional<String> TypeRegistry.prefixOf(String idOrHandle)` and `Optional<DocumentType> TypeRegistry.typeOf(String idOrHandle)` (prefix, then `byPrefix`) replace all seven.
11. **`CONTEXT.md`**: **Snapshot** is a Set's frozen list of items (`Iteration.Snapshot`, `at-task group delete`, the existing "Avoid: snapshot (used for Set items)" under Scan). **Run Snapshot** is the copy of each `enrich` target `start` writes to `runs/<key>/before/` ([Snapshot keys and the end of a Run](TICKET-0063-snapshot-keys-and-the-end-of-a-run.md)): kept per Run, never deleted, keyed by `--run`, else the Handle plus the started instant. **Effective schema**: a type's schema with its Type Extensions merged in, what `validate`, `lint`, `finish` and Filter Expressions check against and `schema <type>` prints ([Extensible frontmatter and references](TICKET-0016-extensible-frontmatter-and-references.md), [Spec/ADR Tool and Document store](TICKET-0023-spec-adr-tool-and-document-store.md), [Filter Expressions](TICKET-0049-filter-expressions.md); [Naming the Finding Kind's schema in Prompts](TICKET-0066-naming-the-finding-kind-s-schema-in-prom.md) uses it without the phrase).
12. **Tests**: the tests of `task` and `doc` stay unchanged. Tests in `common` change only where they name a Tool's classes or states (`GraphStylesTest`, `FieldKind.STATE` in `FilterExpressionTest` and `FieldSelectionTest`). New unit tests in `common`: `DocumentStoreTest` with a test policy (an extra Tool field caught as a hand edit, `frozen` turning stale evidence from error to warning, a lint rule called at its position); `RevisionsTest`; `InvocationContext.author`; `OperationRequest.revision` and `strings`; `TypeRegistry.prefixOf` and `typeOf`; `GraphStyles` with module classes; `FieldKind.ranked`. `tools/CLAUDE.md` names `StorePolicy` among `common`'s use cases.
13. **Building it**: T-0034, detailed with these items.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/077-detailing-the-neutral-store.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.621832000Z r1 agent:author — imported
