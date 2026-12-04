---
id: T-01M906QR8ZMQTXJ3PT8N0MNB1C
handle: T-0094
type: task
title: Warn on dependencies into the Backlog
status: draft
revision: 1
created: 2026-12-04T09:39:01.561723900Z
updated: 2026-12-04T09:39:01.561723900Z
author: agent:meta
refs:
  - id: T-01M906QK92ZPKWFFVRP2N424P0
    rel: depends-on
    handle: T-0093
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0094-*.md
outputs:
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
---
Build [A Group for open points](roadmap/ticket/TICKET-0094-a-group-for-open-points.md) (input `ticket`): no new mechanism, the Backlog is a disabled Group (by convention `backlog`). `at-task lint` warns when a Task of an enabled Group has a `depends-on` to a Task of a disabled Group. `CONTEXT.md` gets the term Backlog: a disabled Group, kept last, that holds open points no Agent works on until the human moves them into a phase with `at-task update --group`.

Tests: the warning on a scratch Workspace; none when both Groups are enabled or both disabled.

## History

- 2026-12-04T09:39:01.510365200Z r1 agent:meta create content — created
