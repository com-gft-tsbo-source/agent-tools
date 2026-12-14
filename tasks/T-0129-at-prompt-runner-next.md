---
id: T-01M9TAN6QQWTTPAAMSZTKEZZE8
handle: T-0129
type: task
title: at-prompt-runner next
status: draft
revision: 1
created: 2026-12-14T13:07:47.609670100Z
updated: 2026-12-14T13:07:47.609670100Z
author: agent:meta
refs:
  - id: T-01M9TAN0NHCASJAE3WAA4Z78M8
    rel: depends-on
    handle: T-0128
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
  - name: one-next
    glob: roadmap/ticket/TICKET-0117-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: waits
    glob: roadmap/ticket/TICKET-0120-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 9 of the phase file (input `phase`): `at-prompt-runner next` shows the one next item over both stores, as [One next across Tasks and tickets](roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md) (input `one-next`) decides, with the waits of [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) and [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) (inputs `uninterrupted`, `waits`).

- The order: a ticket an open Blocker names, then a ready Task (as `at-task next`), then the Map's frontier, then the Map; it only shows, claims nothing; exits 0, 10, 14 and 11 as decided.
- It reuses the use cases of `at-task` and `at-roadmap`, never duplicating their rules.
- Tested in scratch Workspaces for each branch and exit code; `--format md` checked.

## History

- 2026-12-14T13:07:47.540666200Z r1 agent:meta create content — created
