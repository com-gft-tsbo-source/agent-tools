---
id: T-01MB6B2K8QYNYRGWPFXFS8PNNG
handle: T-0172
type: task
title: The review and the closing of a Group in at-task
status: draft
revision: 1
created: 2026-12-31T15:21:41.404008814Z
updated: 2026-12-31T15:21:41.404008814Z
author: agent:meta
refs:
  - id: T-01MB6A807AVRKX4Y4894HMPBQ4
    rel: depends-on
    handle: T-0171
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0208
    glob: roadmap/ticket/TICKET-0208-*.md
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/group.schema.json
rework: 0
attempts: 0
blockers: []
---
Build items 7, 9 and 10 of [The review and the closing of a Group as special Tasks](roadmap/ticket/TICKET-0208-the-review-and-the-closing-of-a-group-as.md) (input `t0208`): the Group field `review-and-close: none`, absent by default and set with `group create` and `group update`; the warnings of `at-task lint` on a missing review or closing and on their order; `create`, `update` and `lint` as Agent Commands, `update` still refusing an Agent what is the human's. The templates of that ticket are P9's.

Tests: a Group whose own `group-detail` Task is `done` without a review or closing gets the warning, one that opts out or has no such Task does not; a Task neither before nor after the review, and a closing that misses a Task, get the order warning, indirect dependencies counting and cancelled Tasks not; the warnings never make `lint` fail. `at-task lint` on this repository's own Workspace shows no new warning that is wrong.

## History

- 2026-12-31T15:21:41.353055288Z r1 agent:meta create content — created
