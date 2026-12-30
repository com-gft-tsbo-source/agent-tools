---
id: T-01M9TAPJBH5R8CWJBTDPWTHCF1
handle: T-0136
type: task
title: Detail P7
status: draft
revision: 4
created: 2026-12-14T13:08:32.260493500Z
updated: 2026-12-30T09:58:33.438406384Z
author: agent:meta
refs:
  - id: T-01M9TAPBBQMZTD3VMY6QWNWQT2
    rel: depends-on
    handle: T-0135
  - id: T-01M9TANXTVGQ7VJWBFNJA731B3
    rel: depends-on
    handle: T-0133
  - id: T-01MB11W1Q6AQYWS752QG0P7FTZ
    rel: depends-on
    handle: T-0138
  - id: T-01MB139ZSCECG87XJCR7PRGFQ0
    rel: depends-on
    handle: T-0149
group: p7
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: next-phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
outputs:
  - path: architecture/roadmap/phase-7-orchestration-tools.md
rework: 0
attempts: 0
blockers: []
task-type: group-detail
---
Derive the Tasks of this Group, `p7`, as its first Task ([Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) items 8 and 13, input `modes`, amending [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 1, input `uninterrupted`): create them and complete the Group's description from the phase file of P7 (input `next-phase`) and the tickets it links, with Deliverables and a 'done when' list in the phase file, and record the Detailing as the Detail step of `CLAUDE.md` says (one Detail ticket naming every new Task, one decision ticket where a decision changes). It builds on [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`) and on the charting of Impact handling on the Map (input `map`): where that charting put Impact handling work into or before P7, the session takes it in. The session settles the Map's fog on the Orchestrator and Parallel Mode and every open ticket the phase file gives to P7: each is decided, an `awaits` of the one P7 Task it affects, or given to a later phase; open tickets are never named by input glob. The Tasks are derived in one grilling session with the human, as Detail P6 (T-0110) was: call the Skill tool with `agent-tools-core:grilling`, right after this Task's Preflight, recording each round with `at-task log`. The last Tasks of `p7` are its review and its closing; no Task details P8. The new Tasks and tickets have no Handles yet: the finish summary names them.

## History

- 2026-12-14T13:08:32.211869300Z r1 agent:meta create content — created
- 2026-12-29T14:04:44.299284850Z r2 agent:wayfinder update content {description, group, depends-on, inputs} — updated
- 2026-12-29T14:29:50.500836488Z r3 agent:meta update content {depends-on} — updated
- 2026-12-30T09:58:33.437676455Z r4 agent:meta update content {task-type} — updated
