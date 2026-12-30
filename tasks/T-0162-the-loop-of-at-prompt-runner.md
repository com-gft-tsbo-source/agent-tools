---
id: T-01MB46TRPZD24YXAJE1BHCQC9C
handle: T-0162
type: task
title: The loop of at-prompt-runner
status: draft
revision: 1
created: 2026-12-30T19:29:01.668403522Z
updated: 2026-12-30T19:29:01.668403522Z
author: agent:meta
refs:
  - id: T-01MB46TM3WBDR03JQMFW1PN7CB
    rel: depends-on
    handle: T-0161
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
  - name: t0169
    glob: roadmap/ticket/TICKET-0169-*.md
  - name: t0013
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: t0155
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: t0005
    glob: roadmap/ticket/TICKET-0005-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build `at-prompt-runner loop` as [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) items 1, 2, 4 and 6 (input `t0197`) decide: one step for each kind of item `next` hands out ([TICKET-0169](roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md)), the stops with their exit codes, going on after a failed Run and stopping after an aborted one ([TICKET-0013](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md)), the events in the stream form of [TICKET-0005](roadmap/ticket/TICKET-0005-cli-conventions.md) item 5 with the final `stopped`. Limits, `--group`, the Stop Summary and `--parallel` come in later Tasks.

Tests, with the `stub` adapter in a scratch Workspace: Preflight, approval, Execute and review of a Task without the human through to exit 11; an agent-driven ticket; a stop at a Blocker, at a human's review, at a human-driven ticket and at a Group to create (exit 10); a failed Run retried up to its Blocker; an AI CLI that cannot be started stops at once (exit 10); the usage limit (exit 13); Ctrl-C (exit 130); a Task changed between `next` and `start`. Check that no input can make the loop repeat a step forever without counting an attempt.

## History

- 2026-12-30T19:29:01.608443108Z r1 agent:meta create content — created
