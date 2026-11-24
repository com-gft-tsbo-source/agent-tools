---
id: T-01M841PA82W49S9J7F7CZERZZ9
handle: T-0035
type: task
title: Move Readiness into common
status: done
revision: 6
created: 2026-11-23T11:12:07.443907900Z
updated: 2026-11-23T14:14:19.094705500Z
author: agent:meta
refs:
  - id: T-01M841P8D0GMR24V08B1DHJQVD
    rel: depends-on
  - id: T-01M849FXC145WY8SJD9W5928D9
    rel: depends-on
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md
  - name: detail-readiness
    glob: architecture/roadmap/tickets/079-detailing-readiness-in-common.md
  - name: contract
    glob: architecture/roadmap/tickets/059-the-roadmap-contract.md
  - name: detail
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: task-model
    glob: architecture/roadmap/tickets/007-task-model.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/Readiness.java
  - path: tools/common/src/test/java/com/gft/tsbo/agenttools/common/usecase/ReadinessTest.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/TaskReadiness.java
rework: 0
attempts: 0
blockers: []
---
Move the derivation of ready and blocked from the task Tool into common, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) item 2 decides (input `decision`) and [Detailing Readiness in common](architecture/roadmap/tickets/079-detailing-readiness-in-common.md) details (input `detail-readiness`, its items are the rules). The roadmap Tool will reuse it for tickets and Maps ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 3-5, input `contract`: blocking as `depends-on` refs, cycles refused, a Map closed only once `reached`). A pure refactor: the behaviour of `at-task` is unchanged and its existing tests pass unchanged.

What to build:

- `com.gft.tsbo.agenttools.common.usecase.Readiness<T>` (079 items 1, 2, 5): built from a function giving a node's blocking refs and a predicate `closed(node)`, with the factory `byStatus(Map<type, Set<status>>)` plus functions for a node's type and status. Over a `Map<String, T>` of nodes by Document ID or Handle it answers, per node, the blocking targets that are not closed, in the order of the refs, a target not found returned as its raw ref; and `ready(node)`, that list being empty. It names no Tool's types or states.
- The cycle check (079 item 3): whether an edge from -> to would close a cycle, a self-edge included, a node not found ending that path. It replaces `PlannedOrder.reaches`; `Planning.dependencyRefs` calls it and keeps its message "depends-on X would make a cycle." and its other checks (target is a Task, Set or Loop; no edge into a later Group). The Group-ranked order in `PlannedOrder.order` stays.
- `task` (079 items 1, 4): `task/usecase/Readiness.java` becomes `TaskReadiness.java` and keeps the Task rules (state, disabled Group, callable, open Blockers, Sets and Loops, inputs, overlapping outputs). Its `depends-on` loop uses the common Readiness with `PlannedOrder::isDone` as `closed`, and keeps the message "depends on X, which is not done." (the Handle of a found target, the raw ref of a missing one). `ReadModel.derived`, `Iteration`, `Transitions` and `TaskList` use `TaskReadiness`; the words `ready`, `waiting` and `blocked` stay in `ReadModel`.

Tests (079 item 6): `ReadinessTest` in common covers readiness (all targets closed, one open, a missing target, a custom predicate, `byStatus` with closing statuses per type and a Map closed only once `reached`) and the cycle check (self-edge, direct, transitive, an edge that closes none, a missing node on the path). No CLI changes, so no new `--format md` output; the existing task tests pin the messages and pass without edits.

The human runs 'Detail T-0035' before 'Work on T-0035' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15); this is that detail.

## History

- 2026-11-23T11:12:07.426142000Z agent:meta — created
- 2026-11-23T13:28:32.218557100Z agent:meta — updated depends-on
- 2026-11-23T14:06:20.535865700Z agent:meta — updated description, inputs, outputs
- 2026-11-23T14:08:36.863024300Z agent:coder [open → in-progress] — started
- 2026-11-23T14:10:54.069625200Z agent:coder — Readiness<T> in common with tests (open targets, byStatus, closesCycle); task's class renamed TaskReadiness, its depends-on rule and Planning's cycle check use it; PlannedOrder.reaches removed; tools/CLAUDE.md updated.
- 2026-11-23T14:12:03.200751600Z agent:coder [in-progress → in-review] — finished: Readiness<T> in common (open blocking targets, byStatus, closesCycle) with its tests; task's rules in TaskReadiness on top, Planning's cycle check through it, PlannedOrder.reaches removed; reviewers should also look at Planning.dependencyRefs, PlannedOrder and tools/CLAUDE.md.; waiting for review
- 2026-11-23T14:14:19.094705500Z human:tsbo [in-review → done] — approved in REVIEW-0039
