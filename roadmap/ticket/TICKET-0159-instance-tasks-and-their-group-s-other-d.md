---
id: TICKET-01M9TE992CVQ2N3D3VGFKPKZET
handle: TICKET-0159
type: ticket
title: Instance Tasks and their Group's other defaults
status: open
revision: 1
created: 2026-12-14T14:11:11.078391600Z
updated: 2026-12-14T14:11:11.078391600Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# Instance Tasks and their Group's other defaults

## Question

A Loop's Instance Tasks take only their step's own fields and the Loop's preflight, quality-check and consult blocks; the Group's other defaults (role, template, review, inputs, labels, ...) never reach them, since Loop expansion bypasses Planning. Do Instance Tasks take their Group's other defaults, a step's own fields over them as for a Task created in the Group? Found in the Preflight of T-0123, which leaves it out.

## History

- 2026-12-14T14:11:11.007668100Z r1 agent:coder ticket create content — created
