---
id: T-01M9TAMKS0PB0Q468V962YDXVS
handle: T-0126
type: task
title: at-prompt-runner run --task
status: draft
revision: 1
created: 2026-12-14T13:07:28.183535500Z
updated: 2026-12-14T13:07:28.183535500Z
author: agent:meta
refs:
  - id: T-01M9TAMDF97WVEVWWW9ZBHNQX5
    rel: depends-on
    handle: T-0125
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
  - name: cli
    glob: roadmap/ticket/TICKET-0003-*.md
  - name: task-model
    glob: roadmap/ticket/TICKET-0007-*.md
  - name: recovery
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-{0033,0142}-*.md
  - name: consult-levels
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 6 of the phase file (input `phase`): `at-prompt-runner run --task <T>` runs one Run of a Task, as [prompt-runner and source-inventory in P6](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) (input `decision`) items 1 to 4 decide, on the stop rules of [Task model](roadmap/ticket/TICKET-0007-task-model.md) and [Recovering from aborted Runs](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) (inputs `task-model`, `recovery`), the Stages of [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) and [Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `stages`) and the consult of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) (input `consult-levels`).

- Each Stage (Preflight, Execute, Quality check) is its own Run: `at-task start` with the Run's handle, `at-template render --task`, the Prompt on stdin to the adapter, working directory the Workspace root, the access level from the role through the config; nothing is staged.
- The Run outcome follows what the Agent did through its Agent Commands (`finish`, `blocker add`, `consult`); an end without any of them, an adapter error or the wall-clock timeout (`failed`, reason `timeout`, the process tree killed) releases the Task with `at-task release`.
- The prompt-runner passes `--run` to the Agent Commands of the Run (the environment the Agent sees names it), so [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (input `own-writes`) applies.
- Tested with the `stub` adapter in scratch Workspaces: each Stage, each outcome, the timeout and the Run record.

## History

- 2026-12-14T13:07:28.133367900Z r1 agent:meta create content — created
