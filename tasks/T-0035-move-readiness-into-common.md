---
id: T-01M841PA82W49S9J7F7CZERZZ9
handle: T-0035
type: task
title: Move Readiness into common
status: open
revision: 2
created: 2026-11-23T11:12:07.443907900Z
updated: 2026-11-23T13:28:32.218557100Z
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
rework: 0
attempts: 0
blockers: []
---
Move the derivation of ready and blocked from the task Tool into common, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) item 2 decides (input `decision`): a generic computation over blocking edges with a per-type set of closing statuses, which the roadmap Tool will reuse for tickets and Maps ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) items 3-5, input `contract`: blocking as `depends-on` refs; a Map counts as closed once `reached`). Start from `task/usecase/Readiness.java` and the derivation in `task/usecase/ReadModel.java`; `task` keeps its own rules (Groups, Sets and Loops, inputs, outputs, Blockers) on top. The generic part also offers the cycle check that `task` already applies on write, so the roadmap Tool can refuse cycles the same way.

A pure refactor: the behaviour of `at-task` is unchanged and its existing tests pass unchanged; the generic part gets unit tests of its own in `common`.

The human runs 'Detail T-0035' before 'Work on T-0035' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15).

## History

- 2026-11-23T11:12:07.426142000Z agent:meta — created
- 2026-11-23T13:28:32.218557100Z agent:meta — updated depends-on
