---
id: T-01MB46T0Q6F4SRS7Y4T98ST8C8
handle: T-0156
type: task
title: The human's report after an Agent's approval
status: draft
revision: 1
created: 2026-12-30T19:28:37.098895245Z
updated: 2026-12-30T19:28:37.098895245Z
author: agent:meta
refs:
  - id: T-01M9TAPJBH5R8CWJBTDPWTHCF1
    rel: depends-on
    handle: T-0136
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0196
    glob: roadmap/ticket/TICKET-0196-*.md
  - name: t0065
    glob: roadmap/ticket/TICKET-0065-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build [TICKET-0196](roadmap/ticket/TICKET-0196-the-human-s-report-after-an-agent-s-appr.md) (input `t0196`), which amends the rule of [TICKET-0065](roadmap/ticket/TICKET-0065-detailing-the-human-frontends.md) (input `t0065`) that a Task has one open Review Report: a report `at-task review submit` has linked to its Task no longer counts as open, neither in `at-review create` nor in the check of `at-doc`'s writes and `lint`. An unlinked one counts as before.

Tests: under `review: agent+human` an Agent's approving report is submitted, then the human's `at-review create` works at once and their approval moves the Task to `done`; a second report beside an unlinked one is still refused; `lint` is clean after the first case. Bring the help texts and the Prompt `review-task`, where they describe the rule, in line.

## History

- 2026-12-30T19:28:37.048342173Z r1 agent:meta create content — created
