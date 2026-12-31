---
id: T-01MB6B38BZF15YFZ09HQ5MBKV5
handle: T-0179
type: task
title: Scope on Documents and Groups
status: draft
revision: 1
created: 2026-12-31T15:22:03.011890900Z
updated: 2026-12-31T15:22:03.011890900Z
author: agent:meta
refs:
  - id: T-01MB6B355PS1FPQATH3C4BQH3W
    rel: depends-on
    handle: T-0178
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
  - name: t0017
    glob: roadmap/ticket/TICKET-0017-*.md
  - name: t0049
    glob: roadmap/ticket/TICKET-0049-*.md
outputs:
  - path: tools/doc/src/main/resources/openapi.yaml
  - path: tools/task/src/main/resources/openapi.yaml
  - path: types/document.schema.json
  - path: types/group.schema.json
rework: 0
attempts: 0
blockers: []
---
Build item 3 of [Repeating Loops, scope and token batching](roadmap/ticket/TICKET-0213-repeating-loops-scope-and-token-batching.md) (input `t0213`): the optional field `scope` on every Document and on Groups, set by the commands that write them; a filter that includes everything below a scope in `at-doc find` and `list` and in `at-task list` and `group list`. It hides nothing and restricts no references. Settle in the Preflight how the filter is written, and whether Tasks and tickets, which are Documents too, take the field.

Tests: `billing` finds `billing/invoicing` and not `billing-old`; a Document without a scope is found without the filter as before; a malformed scope is refused.

## History

- 2026-12-31T15:22:02.961134819Z r1 agent:meta create content — created
