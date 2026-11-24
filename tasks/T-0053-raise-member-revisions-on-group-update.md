---
id: T-01M86XGETFSVHQ6PF91XTGXYZX
handle: T-0053
type: task
title: Raise member revisions on group update
status: open
revision: 2
created: 2026-11-24T13:56:44.514263500Z
updated: 2026-11-24T13:57:02.994321400Z
author: agent:meta
refs:
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
    rel: depends-on
    handle: T-0037
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: groups
    glob: architecture/roadmap/tickets/024-managing-groups.md
  - name: templated
    glob: architecture/roadmap/tickets/011-templated-task-definitions.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
rework: 0
attempts: 0
blockers: []
order: 37.875
---
Build item 11 of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md): group update raises the revision of every member Task whose rendered definition changes, with a History entry naming the Group. Outline: to be detailed with 'Detail' before work starts.

## History

- 2026-11-24T13:56:44.495479400Z agent:meta — created
- 2026-11-24T13:57:02.994321400Z agent:meta — moved after T-0052
