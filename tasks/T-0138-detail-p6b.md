---
id: T-01MB11W1Q6AQYWS752QG0P7FTZ
handle: T-0138
type: task
title: Detail P6b
status: draft
revision: 1
created: 2026-12-29T14:04:37.483264661Z
updated: 2026-12-29T14:04:37.483264661Z
author: agent:wayfinder
refs:
  - id: T-01M9TAPBBQMZTD3VMY6QWNWQT2
    rel: depends-on
    handle: T-0135
group: p6b
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: decision
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: detail-p6
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: next-order
    glob: roadmap/ticket/TICKET-0169-*.md
  - name: adr
    id: ADR-0012
  - name: review-method
    glob: roadmap/ticket/TICKET-0070-*.md
outputs:
  - path: architecture/roadmap/phase-6b-interaction-modes.md
rework: 0
attempts: 0
blockers: []
---
Derive the Tasks of this Group, `p6b`, from its phase file (input `phase`) and [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `decision`), whose items are decided and are not asked again. Write Deliverables and a 'done when' list into the phase file, and record the Detailing as the Detail step of `CLAUDE.md` says: one Detail ticket naming every new Task, one decision ticket where a decision changes. The Tasks are derived in one grilling session with the human, as Detail P6 (T-0110) was: call the Skill tool with `agent-tools-core:grilling`, right after this Task's Preflight, recording each round with `at-task log`.

The session settles what item 13's closing paragraph leaves open: the names of the command, the config key and the fields; how the mark `user` or `agent` is stored and shown, on Tasks, Detail tickets and the decision tickets of item 5; the changes to the Preflight Prompt, the Task Prompt and `CLAUDE.md`; the Prompt of the reviewing Agent; the place, form and exit code of the next Group in `at-prompt-runner next` (item 11), which has to come before the rest of the Map's frontier, and whether the order stated in ADR-0012 (input `adr`) then needs a successor, a step for the human.

The last Tasks of `p6b` are its review and its closing; the closing asks the human to supersede the Transformation Plan for the Group `p6b`. No Task details the next phase: 'Detail P7' (T-0136) already waits in the Group `p7`. Add the closing of `p6b` to its `depends-on`. Complete the working rules in the Group's description (`at-task group update`). The new Tasks and tickets have no Handles yet: the finish summary names them.

## History

- 2026-12-29T14:04:37.435120953Z r1 agent:wayfinder create content — created
