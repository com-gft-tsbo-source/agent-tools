---
id: T-01M9TAM7PKZAP5463WR28S414X
handle: T-0124
type: task
title: A Run on at-doc writes
status: draft
revision: 1
created: 2026-12-14T13:07:15.824306600Z
updated: 2026-12-14T13:07:15.824306600Z
author: agent:meta
refs:
  - id: T-01M9TAM1FXDZ9QB0WPPNYVN2X5
    rel: depends-on
    handle: T-0123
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
    glob: roadmap/ticket/TICKET-0141-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: pins
    glob: roadmap/ticket/TICKET-0149-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Deliverable 4 of the phase file (input `phase`): a Task's own Run changing an input Document no longer makes its Preflight Pin stale, as [A Run on at-doc writes](roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md) (input `decision`) decides, by the rules of [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (input `own-writes`) on the Pin in refs of [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `pins`).

- Every `at-doc` write that adds a History line takes `--run <RUN>` and records it there, as `at-roadmap`'s writes do; `at-spec` keeps its human commands.
- `at-task`'s Preflight Pin checks an input Document's History as it does a ticket's: a change made only by the Task's own Runs moves into the Pin, a mixed change stays stale.
- Test both cases, plus a Document changed without `--run`, in a scratch Workspace.

## History

- 2026-12-14T13:07:15.721227300Z r1 agent:meta create content — created
