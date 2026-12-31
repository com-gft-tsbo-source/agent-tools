---
id: T-01MB6B3Q5D6FEB78SR6TVKRBAF
handle: T-0184
type: task
title: Loops that repeat until a condition holds
status: draft
revision: 1
created: 2026-12-31T15:22:18.160797942Z
updated: 2026-12-31T15:22:18.160797942Z
author: agent:meta
refs:
  - id: T-01MB6B3M6N5368A0ECVTZS21AD
    rel: depends-on
    handle: T-0183
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0213
    glob: roadmap/ticket/TICKET-0213-*.md
  - name: t0012
    glob: roadmap/ticket/TICKET-0012-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/loop.schema.json
rework: 0
attempts: 0
blockers: []
---
Build items 1 and 2 of [Repeating Loops, scope and token batching](roadmap/ticket/TICKET-0213-repeating-loops-scope-and-token-batching.md) (input `t0213`): a Loop with `until` instead of `for-each`, `next` creating one round at a time and checking the condition after each, `max-rounds` mandatory and a Blocker when it is reached. Settle in the Preflight how a round sees the one before it, what the human's answer to the Blocker does, and what `redo`, `lint` and the graph make of such a Loop.

Tests: a template and a command as condition; a condition true after the first round; a failing condition as a Failed Run, as for `filter`; `max-rounds` reached; dependants wait for the last round; `for-each` and `until` together or neither is refused. End to end with the `stub` adapter in a scratch Workspace: a Loop repeats changing the model and running `at-reflexion` until it has converged.

## History

- 2026-12-31T15:22:18.103888234Z r1 agent:meta create content — created
