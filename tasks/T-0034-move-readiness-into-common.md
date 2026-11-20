---
id: T-01M7WX4CE0B9RP6PNE1F8J543F
handle: T-0034
type: task
title: Move Readiness into common
status: open
revision: 1
created: 2026-11-20T16:37:44.527323900Z
updated: 2026-11-20T16:37:44.527323900Z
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
Move the derivation of ready and blocked from the task Tool into common, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 1 and 3 decide (input `decision`): a generic computation over blocking edges with a per-type set of closing statuses, which the roadmap Tool will reuse for tickets and Maps. Start from `task/usecase/Readiness.java` and the derivation in `task/domain/TaskState.java`; `task` keeps its own rules (stages, attempts, review) on top.

A pure refactor: the behaviour of `at-task` is unchanged and its existing tests pass unchanged; the generic part gets unit tests of its own in `common`.

Also add the terms "Snapshot" and "effective schema" to `CONTEXT.md` (P2 review finding 21, input `review`), worded from the tickets that introduced them ([Snapshot keys and the end of a Run](architecture/roadmap/tickets/063-snapshot-keys-and-the-end-of-a-run.md), [Naming the Finding Kind's schema in Prompts](architecture/roadmap/tickets/066-naming-the-finding-kind-s-schema-in-prompts.md)).

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15): class names, the port shape and the tests are settled there.

## History

- 2026-11-20T16:37:44.512559500Z agent:meta — created
