---
id: T-01M841P8D0GMR24V08B1DHJQVD
handle: T-0034
type: task
title: Make the shared Document store neutral
status: open
revision: 1
created: 2026-11-23T11:12:05.562236000Z
updated: 2026-11-23T11:12:05.562236000Z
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
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: review
    glob: architecture/roadmap/reviews/phase-2-review.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/StorePolicy.java
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
---
Make `common` name no Tool's types, fields or states, and move the helpers that the roadmap Tool would otherwise copy a third time, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 1, 9 and 10 decide (input `decision`):

- Each Tool hands `DocumentStore` a `StorePolicy` naming its Tool-owned fields, when a Document is frozen and its extra `lint` rules. `DocumentStore.TOOL_FIELDS`, the `status == draft` check in `lint` and its `finding` branch move to `doc`.
- The order of states is a parameter of `FilterType`; `FieldKind.STATE` no longer lists the Task states.
- `GraphStyles` keeps the mechanism and the shared classes (missing, stub); `task` and `doc` bring their own classes.
- The revision check (now in `DocumentStore.update`, `doc`'s `Writes.requireRevision` and `task`'s `Transitions.start`), `author()` and the request helpers `revision` and `strings` (in `DocModule` and `TaskModule`) and 'prefix of an ID or Handle' (five copies) move into `common`. `filterHelp` and the graph assembly stay with their Tools.

A pure refactor: the behaviour of `at-task` and `at-doc` is unchanged and their existing tests pass unchanged; the new parts get unit tests of their own in `common`.

Also add the terms 'Snapshot' and 'effective schema' to `CONTEXT.md` (P2 review finding 21, input `review`), worded from the tickets that introduced them ([Snapshot keys and the end of a Run](architecture/roadmap/tickets/063-snapshot-keys-and-the-end-of-a-run.md), [Naming the Finding Kind's schema in Prompts](architecture/roadmap/tickets/066-naming-the-finding-kind-s-schema-in-prompts.md)).

The human runs 'Detail T-0034' before 'Work on T-0034' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15): class names, the port shapes and the tests are settled there.

## History

- 2026-11-23T11:12:05.536812000Z agent:meta — created
