---
id: T-01MB46V78C8D2A1Y169R9S0GEV
handle: T-0166
type: task
title: Parallel Mode in the loop
status: draft
revision: 1
created: 2026-12-30T19:29:16.560696149Z
updated: 2026-12-30T19:29:16.560696149Z
author: agent:meta
refs:
  - id: T-01MB46V3P2ABQQWSDW0P9H0QGW
    rel: depends-on
    handle: T-0165
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: t0013
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: t0168
    glob: roadmap/ticket/TICKET-0168-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
---
Build `loop --parallel <n>` as [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) items 9, 10, 12 and 13 (input `t0197`) decide, on `at-task ready` of the Task before this one: the grant for one call, refused for an Agent as author; up to `n` Runs of Tasks at once, a free place filled when a Run ends; a ticket and an Execute Run without declared outputs alone; on a stop nothing new starts and the active Runs finish; Ctrl-C ends them all and releases their Tasks. The help text names the risk of the shared working tree.

Tests, with the `stub` adapter: two Runs overlap in time and never more than `n`; overlapping outputs, a ticket and a Task without outputs are not run beside others; a Blocker, an aborted Run and a limit while another Run is active; Ctrl-C with two active Runs; the Run records and the stop event complete and in order; `--group` with `--parallel`. Tests must not depend on timing.

## History

- 2026-12-30T19:29:16.513206567Z r1 agent:meta create content — created
