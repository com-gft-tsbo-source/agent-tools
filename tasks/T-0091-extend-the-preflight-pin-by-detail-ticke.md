---
id: T-01M906Q73DDHANT4KRBYER2YB7
handle: T-0091
type: task
title: Extend the Preflight Pin by Detail tickets and the Task's own Runs
status: draft
revision: 1
created: 2026-12-04T09:38:43.973108900Z
updated: 2026-12-04T09:38:43.973108900Z
author: agent:meta
refs:
  - id: T-01M906Q3HWEZHBYWCKTNHA1QTW
    rel: depends-on
    handle: T-0090
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: detail-pin
    glob: roadmap/ticket/TICKET-0134-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: pin
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: pin-detail
    glob: roadmap/ticket/TICKET-0129-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: prompts/preflight-task.md
rework: 0
attempts: 0
blockers: []
---
Build two amendments of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 4 (input `pin`; the Pin's form is in input `pin-detail`):

1. [A Detail ticket naming a Task as a precondition](roadmap/ticket/TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md) (input `detail-pin`): every Detail ticket naming the Task in `tasks` is in the Pin's `refs`; a new one, or a content change of one, makes the Pin stale. `preflight-task` drops the step that asks the human for `at-task preflight` on the other Tasks a Detail ticket names.
2. [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (input `own-writes`): a change whose History line carries a `run` of one of the Task's own Runs does not make the Pin stale, and `finish` takes its revision into the Pin.

Tests: an open Task gets a new Detail ticket naming it and goes to `draft` on `next`; a Task's Run changes its input ticket with `--run` and its next `start` sees no stale Pin, while the same change without the Run does; the rendered `preflight-task` no longer names `at-task preflight`.

## History

- 2026-12-04T09:38:43.927335000Z r1 agent:meta create content — created
