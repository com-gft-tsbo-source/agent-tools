---
id: T-01M841P8D0GMR24V08B1DHJQVD
handle: T-0034
type: task
title: Make the shared Document store neutral
status: done
revision: 11
created: 2026-11-23T11:12:05.562236000Z
updated: 2026-11-23T13:21:41.796537100Z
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
blockers:
  - id: B1
    question: 'Graph classes (077 item 6): doc''s GraphCliTest expects an exact linkStyle
      for the depends-on edge, but doc''s tests register FakeTaskModule instead of
      task''s module, so if depends-on belongs to task (TaskGraph.CLASSES) that test
      fails. Options: (a, recommended) depends-on becomes a shared class in GraphStyles
      beside stub and missing, since it is a built-in rel of common''s RelDefinition.BUILT_IN
      that both graphs draw; (b) FakeTaskModule (a doc test fixture) declares the
      depends-on class; (c) DocumentGraph.CLASSES repeats depends-on with the same
      style. Also: the order of classDef/linkStyle lines follows the catalogue order.
      With the shared classes first, stub moves ahead of the Task states in at-task
      graph and missing ahead of draft in at-doc graph when they occur; no test asserts
      that order and Mermaid renders the same. Accept that order change (recommended),
      or keep the old order exactly?'
    raised-by: agent:coder
    raised: 2026-11-23T12:48:29.176623500Z
    answer: (a) depends-on becomes a shared class in GraphStyles next to stub and
      missing. It is already a built-in relation in common, and both graphs draw it.
      The side-effect is also accepted.
    resolved-by: human:tsbo
    resolved: 2026-11-23T13:07:50.825750700Z
  - id: B2
    question: 'doc''s GraphCliTest.theConfigOverridesClassesOfEitherGraphAndAnUnknownClassIsAUsageError
      configures ''ready'', a Task graph class, and expects at-doc graph to accept
      it. With the classes per Tool, at-doc accepts the union over the installed Tools;
      in dist/ that includes task''s module, but doc''s tests register FakeTaskModule
      as the stand-in for at-task, which brings no graph classes, so ''ready'' is
      an unknown class (exit 2) there. Options: (a, recommended) FakeTaskModule, the
      stand-in fixture, declares the graph classes of the Tool it stands in for (here
      ''ready'' with the Task graph''s style), so the test file itself stays unchanged
      and still checks that a class only another Tool draws can be configured; (b)
      change the test to configure a shared class instead of ''ready''; (c) another
      way you prefer.'
    raised-by: agent:coder
    raised: 2026-11-23T13:14:54.974407900Z
    answer: (a) FakeTaskModule declares the Task-graph class ready, like the Tool
      it stands in for. The test file stays unchanged and still checks that at-doc
      accepts a class only another Tool draws.
    resolved-by: human:tsbo
    resolved: 2026-11-23T13:17:07.782987900Z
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
- 2026-11-23T12:38:43.705391800Z agent:coder [open → in-progress] — started
- 2026-11-23T12:42:42.086676100Z agent:coder — Step 1: StorePolicy in common, DocumentPolicy in doc, task's policy in TaskModule; DocumentStore.TOOL_FIELDS and the finding branch gone; new DocumentStoreTest cases green.
- 2026-11-23T12:48:00.685917800Z agent:coder — Steps 2 and 4: TaskState.KIND replaces FieldKind.STATE (FieldKind.ranked public); Revisions.require (four copies), InvocationContext.author(), OperationRequest.revision()/strings(), TypeRegistry.prefixOf/typeOf (seven copies); unit tests in common; common, task, doc green.
- 2026-11-23T12:48:27.003431400Z agent:coder — Step 5: CONTEXT.md gains Effective schema (Documents), Snapshot (after Set) and Run Snapshot (after Run).
- 2026-11-23T12:48:29.176623500Z agent:coder [in-progress → open] — blocker raised: Graph classes (077 item 6): doc's GraphCliTest expects an exact linkStyle for the depends-on edge, but doc's tests register FakeTaskModule instead of task's module, so if depends-on belongs to task (TaskGraph.CLASSES) that test fails. Options: (a, recommended) depends-on becomes a shared class in GraphStyles beside stub and missing, since it is a built-in rel of common's RelDefinition.BUILT_IN that both graphs draw; (b) FakeTaskModule (a doc test fixture) declares the depends-on class; (c) DocumentGraph.CLASSES repeats depends-on with the same style. Also: the order of classDef/linkStyle lines follows the catalogue order. With the shared classes first, stub moves ahead of the Task states in at-task graph and missing ahead of draft in at-doc graph when they occur; no test asserts that order and Mermaid renders the same. Accept that order change (recommended), or keep the old order exactly?
- 2026-11-23T13:07:50.825750700Z human:tsbo — blocker B1 resolved: (a) depends-on becomes a shared class in GraphStyles next to stub and missing. It is already a built-in relation in common, and both graphs draw it. Thge side-effect is also accepted.
- 2026-11-23T13:11:10.695664800Z agent:coder [open → in-progress] — started
- 2026-11-23T13:14:53.111673200Z agent:coder — Step 3 and 6: GraphStyles.SHARED (stub, missing, depends-on) plus ToolModule.graphClasses(), union via InvocationContext.graphClasses(); TaskGraph.CLASSES, DocumentGraph.CLASSES; tools/CLAUDE.md updated. All green except doc GraphCliTest's config test, which configures the Task class 'ready' while doc's tests stand in FakeTaskModule for at-task.
- 2026-11-23T13:14:54.974407900Z agent:coder [in-progress → open] — blocker raised: doc's GraphCliTest.theConfigOverridesClassesOfEitherGraphAndAnUnknownClassIsAUsageError configures 'ready', a Task graph class, and expects at-doc graph to accept it. With the classes per Tool, at-doc accepts the union over the installed Tools; in dist/ that includes task's module, but doc's tests register FakeTaskModule as the stand-in for at-task, which brings no graph classes, so 'ready' is an unknown class (exit 2) there. Options: (a, recommended) FakeTaskModule, the stand-in fixture, declares the graph classes of the Tool it stands in for (here 'ready' with the Task graph's style), so the test file itself stays unchanged and still checks that a class only another Tool draws can be configured; (b) change the test to configure a shared class instead of 'ready'; (c) another way you prefer.
- 2026-11-23T13:17:07.782987900Z human:tsbo — blocker B2 resolved: (a) FakeTaskModule declares the Task-graph class ready, like the Tool it stands in for. The test file stays unchanged and still checks that at-doc accepts a class only another Tool draws.
- 2026-11-23T13:17:40.698201300Z agent:coder [open → in-progress] — started
- 2026-11-23T13:19:13.157662900Z agent:coder — Blocker B2 applied: FakeTaskModule declares the Task graph class ready. mvn verify green; at-task graph accepts a doc class from the config in dist/.
- 2026-11-23T13:19:16.104329400Z agent:coder [in-progress → in-review] — finished: Made common's DocumentStore, FieldKind and GraphStyles name no Tool's types, fields or states and moved the shared helpers into common (pure refactor, mvn verify green); beyond the outputs, review Revisions, TypeRegistry.prefixOf/typeOf, InvocationContext.author()/graphClasses(), OperationRequest.revision()/strings(), ToolModule.graphClasses(), the Cli and LocalCalls union of graph classes, and the two fixture changes: GraphStylesTest rewritten and FakeTaskModule declaring 'ready' (Blocker B2); the classDef order now puts shared classes first (Blocker B1).; waiting for review
- 2026-11-23T13:21:41.795034300Z human:tsbo [in-review → done] — approved in REVIEW-0037
