---
id: T-01MB46TWREKDF6SB01YZMJZHB4
handle: T-0163
type: task
title: Limits and one Group in the loop
status: draft
revision: 1
created: 2026-12-30T19:29:05.809969427Z
updated: 2026-12-30T19:29:05.809969427Z
author: agent:meta
refs:
  - id: T-01MB46TRPZD24YXAJE1BHCQC9C
    rel: depends-on
    handle: T-0162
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
  - name: t0155
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) items 5 and 8 (input `t0197`): `max-runs` (exit 12), `max-duration` and `max-cost-usd` (exit 13) in the config under `prompt-runner.loop` and as flags over it, off by default and checked only between Runs, with the number of Runs without a reported cost in the stop event; `loop --group <key>` over `at-task next --group` ([TICKET-0184](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 10).

Tests: each limit from the config, from the flag and both; a running Run is never cut short by a limit; Runs without a cost; a Group that is finished (exit 11), needs the human (exit 10) or waits for another Group; nothing outside the Group is started.

## History

- 2026-12-30T19:29:05.759762429Z r1 agent:meta create content — created
