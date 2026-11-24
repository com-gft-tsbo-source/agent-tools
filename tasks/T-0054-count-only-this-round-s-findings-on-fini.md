---
id: T-01M86XGGZ1DHESJ1X86MMB68QZ
handle: T-0054
type: task
title: Count only this round's Findings on finish
status: open
revision: 2
created: 2026-11-24T13:56:46.706384800Z
updated: 2026-11-24T13:57:03.893946800Z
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
  - name: outputs
    glob: architecture/roadmap/tickets/041-outputs-as-a-contract.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
rework: 0
attempts: 0
blockers: []
order: 37.9375
---
Build item 12 of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md): finish approves only the draft Findings deriving from the Task that changed since the later of its first start and its last successful finish, plus the approved ones. Outline: to be detailed with 'Detail' before work starts.

## History

- 2026-11-24T13:56:46.684136000Z agent:meta — created
- 2026-11-24T13:57:03.889449100Z agent:meta — moved after T-0053
