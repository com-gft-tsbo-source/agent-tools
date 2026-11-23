---
id: T-01M841P8D0GMR24V08B1DHJQVD
handle: T-0034
type: task
title: Make the shared Document store neutral
status: open
revision: 2
created: 2026-11-23T11:12:05.562236000Z
updated: 2026-11-23T12:08:17.607726500Z
author: agent:meta
refs: []
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: detail
    glob: architecture/roadmap/tickets/077-detailing-the-neutral-store.md
  - name: phase-detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2-review.md
  - name: snapshots
    glob: architecture/roadmap/tickets/063-snapshot-keys-and-the-end-of-a-run.md
  - name: schema-016
    glob: architecture/roadmap/tickets/016-extensible-frontmatter-and-references.md
  - name: schema-023
    glob: architecture/roadmap/tickets/023-spec-adr-tool-and-document-store.md
  - name: schema-049
    glob: architecture/roadmap/tickets/049-filter-expressions.md
  - name: schema-066
    glob: architecture/roadmap/tickets/066-naming-the-finding-kind-s-schema-in-prompts.md
  - name: tools-guide
    glob: tools/CLAUDE.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/StorePolicy.java
  - path: tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/DocumentPolicy.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/TaskState.java
  - path: CONTEXT.md
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Make `common` name no Tool's types, fields or states, and move the helpers that the roadmap Tool would otherwise copy a third time into `common`. [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 1, 9 and 10 decide it (input `decision`); [Detailing the neutral store](architecture/roadmap/tickets/077-detailing-the-neutral-store.md) (input `detail`) settles every name, shape and test below. Where the two differ, 077 counts.

A pure refactor: `at-task` and `at-doc` behave exactly as before, and the tests of `task` and `doc` pass without a change. Run them before you start, after each step and at the end.

## What to build

1. **`StorePolicy`** (077 items 1-4): the record `common.usecase.StorePolicy(toolFields, frozen, lint)` with `STORE_FIELDS` (`id, handle, type, revision, created, author, status`), a constructor argument of `DocumentStore`. `DocumentStore.TOOL_FIELDS` goes; `persist` and `handEdit` use the policy's fields, `lint` asks `frozen` instead of `status == draft` and calls the policy's lint rule where the `finding` branch was (after the ref checks, before stale evidence). `doc` gets `doc.usecase.DocumentPolicy` (`TOOL_FIELDS` with `submitted, reworked, approved, superseded`, also used by `Lifecycle`; frozen unless `draft`; the `kind-mismatch` rule). `task`'s policy is built in `TaskModule`: `STORE_FIELDS` only, frozen always. `FindingKinds` stays in `common`.
2. **State order** (077 item 5): delete `FieldKind.STATE`, make `FieldKind.ranked` a public factory, define `TaskState.KIND` in `task`'s domain and pass it in `ReadModel.filterTypes`. `FilterType` stays unchanged.
3. **Graph classes** (077 item 6): `GraphStyles.of(Config, Map<String, String> toolClasses)` keeps the mechanism and the shared `stub` and `missing`; `ToolModule.graphClasses()` (default empty), `TaskGraph.CLASSES` (incl. `depends-on`) and `DocumentGraph.CLASSES`; the CLI adapter collects the union over all installed modules once and offers it as `InvocationContext.graphClasses()`; `TaskList` and `DocModule` call `GraphStyles.of(config, context.graphClasses())`. A configured class only another Tool draws stays valid.
4. **Shared helpers** (077 items 7-10): `common.domain.document.Revisions.require(Handle, long current, long expected)` replaces the four revision checks (`DocumentStore.update`, `Writes.requireRevision`, which goes, `Transitions.start`, `Transitions.requestReview`) with the same conflict; `InvocationContext.author()` as a default method replaces `DocModule.author` and the inlined copy in `TaskModule.settings`; `OperationRequest.revision()` and `OperationRequest.strings(String)` replace the private helpers in `DocModule` and `TaskModule`; `TypeRegistry.prefixOf(String)` and `TypeRegistry.typeOf(String)` replace the seven copies of the type prefix of an ID or Handle. `filterHelp` and the graph assembly stay with their Tools.
5. **`CONTEXT.md`** (077 item 11, P2 review finding 21, input `review`): add Snapshot (a Set's frozen list of items), Run Snapshot (the copies in `runs/<key>/before/`, input `snapshots`) and effective schema (inputs `schema-016`, `schema-023`, `schema-049`, `schema-066`), in the house format.
6. **`tools/CLAUDE.md`**: `StorePolicy` among `common`'s use cases; the `doc` and `task` lines name `DocumentPolicy` and where `task`'s policy is built.

## Tests

Test-first, unit tests in `common` (077 item 12): `DocumentStoreTest` with a test policy (an extra Tool field caught as a hand edit; `frozen` turning stale evidence from an error into a warning; a lint rule called at its position); `RevisionsTest`; `InvocationContext.author`; `OperationRequest.revision` and `strings`; `TypeRegistry.prefixOf` and `typeOf`; `GraphStyles` with module classes, including a class of another module and an unknown one (exit 2); `FieldKind.ranked`. Tests in `common` change only where they name a Tool's classes or states (`GraphStylesTest`, `FieldKind.STATE` in `FilterExpressionTest` and `FieldSelectionTest`). The `--format md` output of no command changes; there are no new commands.

At the end, `DocumentStore`, `FieldKind` and `GraphStyles` name no Tool's types, fields or states (P2b "done when" 1).

## History

- 2026-11-23T11:12:05.536812000Z agent:meta — created
- 2026-11-23T12:08:17.606741500Z agent:meta — updated description, inputs, outputs
