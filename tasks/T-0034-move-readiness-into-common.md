---
id: T-01M7WX4CE0B9RP6PNE1F8J543F
handle: T-0034
type: task
title: Move Readiness into common
status: open
revision: 2
created: 2026-11-20T16:37:44.527323900Z
updated: 2026-11-23T08:51:22.806808200Z
author: agent:meta
refs: []
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: amendment
    glob: architecture/roadmap/tickets/076-resolving-refs-through-their-owner.md
  - name: detail
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: task-model
    glob: architecture/roadmap/tickets/007-task-model.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2-review.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/Readiness.java
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
---
Make the shared Document store neutral, then move the derivation of ready and blocked from the task Tool into common.

**First, a neutral store**, as [Resolving refs through their owner](architecture/roadmap/tickets/076-resolving-refs-through-their-owner.md) items 5 and 6 decide (input `amendment`), so that `common` names no Tool's types, fields or states:

- Each Tool hands `DocumentStore` a `StorePolicy` naming its Tool-owned fields, when a Document is frozen and its extra `lint` rules; `DocumentStore.TOOL_FIELDS`, the `status == draft` check in `lint` and its `finding` branch move to `doc`.
- The order of states is a parameter of `FilterType`; `FieldKind.STATE` no longer lists the Task states.
- `GraphStyles` keeps the mechanism and the shared classes (missing, stub); `task` and `doc` bring their own classes.
- The revision check (now in `DocumentStore.update`, `doc`'s `Writes.requireRevision` and `task`'s `Transitions.start`), `author()` and the request helpers `revision` and `strings` (in `DocModule` and `TaskModule`) and "prefix of an ID or Handle" (five copies) move into `common`. `filterHelp` and the graph assembly stay with their Tools.

**Then Readiness**, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 1 and 3 decide (input `decision`): a generic computation over blocking edges with a per-type set of closing statuses, which the roadmap Tool will reuse for tickets and Maps. Start from `task/usecase/Readiness.java` and the derivation in `task/domain/TaskState.java`; `task` keeps its own rules (stages, attempts, review) on top.

Pure refactors, one commit each: the behaviour of `at-task` and `at-doc` is unchanged and their existing tests pass unchanged; the new parts get unit tests of their own in `common`.

Also add the terms "Snapshot" and "effective schema" to `CONTEXT.md` (P2 review finding 21, input `review`), worded from the tickets that introduced them ([Snapshot keys and the end of a Run](architecture/roadmap/tickets/063-snapshot-keys-and-the-end-of-a-run.md), [Naming the Finding Kind's schema in Prompts](architecture/roadmap/tickets/066-naming-the-finding-kind-s-schema-in-prompts.md)).

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15): class names, the port shape and the tests are settled there.

## History

- 2026-11-20T16:37:44.512559500Z agent:meta — created
- 2026-11-23T08:51:22.806808200Z agent:meta — updated description, inputs
