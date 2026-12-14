---
id: T-01M9TAMVHMW88QNTS03E9ZKNB1
handle: T-0127
type: task
title: The exec adapter for Command Tasks
status: draft
revision: 1
created: 2026-12-14T13:07:36.135608100Z
updated: 2026-12-14T13:07:36.135608100Z
author: agent:meta
refs:
  - id: T-01M9TAMKS0PB0Q468V962YDXVS
    rel: depends-on
    handle: T-0126
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: sets
    glob: roadmap/ticket/TICKET-0012-*.md
  - name: recovery
    glob: roadmap/ticket/TICKET-0013-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 7 of the phase file (input `phase`): `at-prompt-runner run` runs a top-level Command Task through the exec adapter, as [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) item 6 decides, amending [Sets and iteration](roadmap/ticket/TICKET-0012-sets-and-iteration.md) (input `sets`).

- The command runs in the configured shell (`task.shell`) with the timeout; its outcome becomes the Run outcome as [Recovering from aborted Runs](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) (input `recovery`) decides, recorded in a Run record with `command` and `exit-code`.
- `at-task`'s `Shell` port keeps Set generators, Loop filters and the Command Tasks a Set calls; nothing moves out of `at-task`.
- Tested in a scratch Workspace: success, a failing command, the timeout.

## History

- 2026-12-14T13:07:36.084924100Z r1 agent:meta create content — created
