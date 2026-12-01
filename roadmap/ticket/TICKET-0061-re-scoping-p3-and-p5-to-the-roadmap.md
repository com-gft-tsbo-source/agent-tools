---
id: TICKET-01M8EGSPYF8PBAKM6BPHWPWM4Y
handle: TICKET-0061
type: ticket
title: Re-scoping P3 and P5 to the Roadmap
status: open
revision: 2
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-12-01T12:02:37.653710600Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCM7X3ZG1F0SK0BCYF
    rel: depends-on
    handle: TICKET-0047
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: depends-on
    handle: TICKET-0057
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: depends-on
    handle: TICKET-0117
kind: grilling
---
# Re-scoping P3 and P5 to the Roadmap

## Question

P3 plans `author/target-adr` as a Task, and P5 has Meta-Agents that "develop the Transformation Plan with the human and derive Tasks from it". After [The Build Roadmap as Documents](TICKET-0047-the-build-roadmap-as-documents.md) deciding is the `roadmap` Tool's work and implementing is `at-task`'s. What moves, what stays, and how do the phase files change?

To settle: which Prompt Templates of the [Prompt inventory](TICKET-0009-prompt-inventory.md) become Roadmap templates (`author/target-adr`, `meta/transformation-plan`, a "Detail Group N" template) and which stay Task templates; what is left of the P5 Meta-Agents once Tasks are derived from a detailed Group; how prompt-runner (P3) drives tickets next to Tasks (Run records, HITL sessions per 047 item 10 and [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md)); how the Blocker protocol partial names a Roadmap ticket (047, item 15); and whether the analyst templates feed research tickets (047, item 14).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/061-re-scoping-p3-and-p5-to-the-roadmap.md
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
- 2026-12-01T12:02:37.652193500Z r2 agent:meta — updated blocked-by
