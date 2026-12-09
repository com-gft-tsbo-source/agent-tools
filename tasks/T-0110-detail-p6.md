---
id: T-01M96HB4XP2YA1DXKEGVRKHMVS
handle: T-0110
type: task
title: Detail P6
status: draft
revision: 3
created: 2026-12-06T20:39:49.433967621Z
updated: 2026-12-09T10:04:44.419950200Z
author: agent:meta
refs:
  - id: T-01M9D461SHN8ME3Z9RQEZ8SS1H
    rel: depends-on
    handle: T-0119
group: p5b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0138-*.md
outputs:
  - path: architecture/roadmap/phase-6-the-new-tools.md
rework: 0
attempts: 0
blockers: []
---
Derive the next Task List, as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 1 (input `uninterrupted`) puts it at the end of the list: create Group `p6` and its Tasks from the phase file of P6 (input `phase`) and the tickets it links, with Deliverables and a 'done when' list in the phase file, and record the Detailing as the Detail step of `CLAUDE.md` says (one Detail ticket naming every new Task, a decision ticket where a decision changes). It builds on the renumbering (input `decision`). [A Run on at-doc writes](roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md), open, was given to P6 by the P4 review: the session settles it (decided, an `awaits` of the one P6 Task it affects, or a later phase); open tickets are never named by input glob. The Tasks are derived in one grilling session with the human, as Detail P5 (T-0099) was: call the Skill tool with `agent-tools-core:grilling` (not another plugin's grilling), right after this Task's Preflight, recording each round with `at-task log`. The last Tasks of `p6` are its review, its closing and 'Detail P7'. The new Group, Tasks and tickets have no Handles yet: the finish summary names them.

## History

- 2026-12-06T20:39:49.396743915Z r1 agent:meta create content — created
- 2026-12-09T09:39:00.673794500Z r2 agent:meta update content {group, depends-on} — updated
- 2026-12-09T10:04:44.419950200Z r3 agent:meta update content {depends-on} — updated
