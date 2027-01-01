---
id: T-01MB6B355PS1FPQATH3C4BQH3W
handle: T-0178
type: task
title: at-facts
status: draft
revision: 2
created: 2026-12-31T15:21:59.738308494Z
updated: 2027-01-01T20:34:42.913415581Z
author: agent:meta
refs:
  - id: T-01MB6B3254ZYA2FHRQ7Z0428GN
    rel: depends-on
    handle: T-0177
  - id: TICKET-01MB7244GD8WHQQ9E7PBB5MA5Q
    rel: awaits
    handle: TICKET-0221
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0018
    glob: roadmap/ticket/TICKET-0018-*.md
  - name: t0174
    glob: roadmap/ticket/TICKET-0174-*.md
  - name: t0210
    glob: roadmap/ticket/TICKET-0210-*.md
outputs:
  - path: tools/facts/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Release the second Executable of the `facts` Tool, `at-facts`, by the tags of its operations, as [Source inventory facts](roadmap/ticket/TICKET-0018-source-inventory-facts.md) item 1 decides (input `t0018`), with `find` and `kinds` shared: `show <fact-id>` (one entity with its relations, an Agent Command), `related` (traversal over relations, by kind, direction and depth, safe on cycles) and `diff <scan> <scan>`.

Tests: each operation on a fixture; `at-source-inventory` offers none of the three; an unknown Fact or Scan is exit 3; `related` ends on a cycle; `diff` names Facts added, removed and changed.

## History

- 2026-12-31T15:21:59.689201714Z r1 agent:meta create content — created
- 2027-01-01T20:34:42.912845819Z r2 agent:meta update content {awaits} — updated
