---
id: T-01MB46V3P2ABQQWSDW0P9H0QGW
handle: T-0165
type: task
title: Approvals and reviews in at-task ready
status: draft
revision: 1
created: 2026-12-30T19:29:12.902014548Z
updated: 2026-12-30T19:29:12.902014548Z
author: agent:meta
refs:
  - id: T-01MB46V0AK2CRP335K0PAVQ8HZ
    rel: depends-on
    handle: T-0164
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
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: t0190
    glob: roadmap/ticket/TICKET-0190-*.md
  - name: t0013
    glob: roadmap/ticket/TICKET-0013-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 11 (input `t0197`) and the first rule of item 13: `at-task ready` returns the approvals and reviews an Agent may do with `action: approve` or `action: review`, before the Ready Tasks, as `next` does ([TICKET-0184](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 11, [TICKET-0190](roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md)), no longer in `waiting-for-human`; it gets `--group <key>` with the exit codes of `next --group`; and it marks or holds back a Task without declared outputs so that its Execute Run can run alone. A review already claimed is not returned.

Tests: both actions and their order before Ready Tasks; `--group` with exits 0, 10, 11 and 14; overlapping outputs with a running Task and with one under review; a Task without outputs beside others and alone.

## History

- 2026-12-30T19:29:12.844454010Z r1 agent:meta create content — created
