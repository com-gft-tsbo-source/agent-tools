---
id: T-01M841PC8JHXZGB71XZ7NQDSMH
handle: T-0036
type: task
title: Move Run and Lease into common
status: open
revision: 1
created: 2026-11-23T11:12:09.509495100Z
updated: 2026-11-23T11:12:09.509495100Z
author: agent:meta
refs:
  - id: T-01M841PA82W49S9J7F7CZERZZ9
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
  - name: recovery
    glob: architecture/roadmap/tickets/013-recovering-from-aborted-runs.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/Lease.java
rework: 0
attempts: 0
blockers: []
---
Move Run and Lease from the task Tool into common, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) item 3 decides (input `decision`): claim with a Run, `lease-until`, expiry, `release` with the outcome `aborted` or `failed`, attempts and `recover`, with the fields and statuses given per type. Each Tool keeps its consequences (`task` raises a Blocker above the attempts limit). Start from the Lease parts of `task/usecase/Transitions.java` and from `task/usecase/Recovery.java`. Add an option that renews the Lease on a logged step (to now plus the configured length), which the roadmap Tool's `log` will use ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) item 13, input `contract`); `at-task` does not use it.

A pure refactor for `task`: its behaviour and existing tests (`RecoveryCliTest` above all) stay unchanged; the generic part, the renewal included, gets unit tests in `common`.

The human runs 'Detail T-0036' before 'Work on T-0036' ([Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 15).

## History

- 2026-11-23T11:12:09.490974200Z agent:meta — created
