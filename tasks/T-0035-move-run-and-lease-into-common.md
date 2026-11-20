---
id: T-01M7WX4ECA0FVKTNES5FZ0EBYG
handle: T-0035
type: task
title: Move Run and Lease into common
status: open
revision: 1
created: 2026-11-20T16:37:46.515204400Z
updated: 2026-11-20T16:37:46.515204400Z
author: agent:meta
refs:
  - id: T-01M7WX4CE0B9RP6PNE1F8J543F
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
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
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
Move Run and Lease from the task Tool into common, as [Moving shared machinery into common](architecture/roadmap/tickets/058-moving-shared-machinery-into-common.md) items 2 and 3 decide (input `decision`): claim with a Run, `lease-until`, expiry, `release` and `recover`, with the fields and statuses given per type. Start from the Lease parts of `task/usecase/Transitions.java` and from `task/usecase/Recovery.java`. Add an option that renews the Lease on a logged step (to now plus the configured length), which the roadmap Tool's `log` will use ([The roadmap contract](architecture/roadmap/tickets/059-the-roadmap-contract.md) item 8); `at-task` does not use it.

A pure refactor for `task`: its behaviour and existing tests stay unchanged; the generic part, the renewal included, gets unit tests in `common`.

This Task gets its own Detail pass before it starts ([Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 15).

## History

- 2026-11-20T16:37:46.500059300Z agent:meta — created
