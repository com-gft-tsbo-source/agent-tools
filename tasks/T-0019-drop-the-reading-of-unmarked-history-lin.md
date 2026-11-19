---
id: T-01M7MD7YD1MAGXAX5XW46D5RSY
handle: T-0019
type: task
title: Drop the reading of unmarked History lines
status: open
revision: 1
created: 2026-11-17T09:26:08.562240Z
updated: 2026-11-17T09:26:08.562240Z
author: agent:meta
refs:
  - id: T-01M7MAPFZPJ073H3WCTA5QQSF1
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
outputs: []
rework: 0
attempts: 0
blockers: []
---
Outline, to be detailed. 'Outputs as a contract' (item 12) reads History lines without a state-change marker by their text, but only before a Task's first marked line, so the Tasks written before the markers need no rewrite. That rule is transitional: remove it from domain.History once no open Task relies on it, before P3's first end-to-end check against the Test Project. Decide then whether old Histories get their markers added or are left as they are.

## History

- 2026-11-17T09:26:08.541177500Z agent:meta — created
