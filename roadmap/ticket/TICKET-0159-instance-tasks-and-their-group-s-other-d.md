---
id: TICKET-01M9TE992CVQ2N3D3VGFKPKZET
handle: TICKET-0159
type: ticket
title: Instance Tasks and their Group's other defaults
status: resolved
revision: 3
created: 2026-12-14T14:11:11.078391600Z
updated: 2026-12-31T15:21:37.183847340Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: amends
    handle: TICKET-0012
  - id: TICKET-01M9CX01CJY17FYG0VX54VHBFC
    rel: amends
    handle: TICKET-0147
kind: grilling
gist: 'Yes: a Loop''s steps take their Group''s other defaults as a Task does, the
  step''s own fields winning, merged when the Loop is created; existing Loops stay
  as they are'
resolved: 2026-12-31T15:21:37.178787937Z
---
# Instance Tasks and their Group's other defaults

## Question

A Loop's Instance Tasks take only their step's own fields and the Loop's preflight, quality-check and consult blocks; the Group's other defaults (role, template, review, inputs, labels, ...) never reach them, since Loop expansion bypasses Planning. Do Instance Tasks take their Group's other defaults, a step's own fields over them as for a Task created in the Group? Found in the Preflight of T-0123, which leaves it out.

## Resolution

Grilled with the human on 2026-12-31 in the Detailing of P8 (T-0171, its Clarifications hold the questions). Amends [Sets and iteration](TICKET-0012-sets-and-iteration.md) (item 8) and [A Loop and its Group's defaults](TICKET-0147-a-loop-and-its-group-s-defaults.md). Yes: a Loop's steps take their Group's other defaults (role, template, review, inputs, labels and the rest) as a Task created in the Group does, the step's own fields winning. They are merged when the Loop is created, as its preflight, quality-check and consult blocks are. Existing Loops stay as they are. Built in P8.

## History

- 2026-12-14T14:11:11.007668100Z r1 agent:coder ticket create content — created
- 2026-12-31T15:21:36.036183254Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-31T15:21:37.179435272Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
