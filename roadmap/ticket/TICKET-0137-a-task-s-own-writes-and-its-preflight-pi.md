---
id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
handle: TICKET-0137
type: ticket
title: A Task's own writes and its Preflight Pin
status: open
revision: 1
created: 2026-12-04T08:27:55.161571500Z
updated: 2026-12-04T08:27:55.161571500Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# A Task's own writes and its Preflight Pin

## Question

When a Task's own Run changes one of its input Documents or tickets (T-0076 changed TICKET-0126, an input, in its migration), the next start sees a stale Preflight Pin and runs the Preflight again, a further Run each time (P3 review finding 21). Should the Pin ignore a change the Task's own Run made, and if so, how does it tell the Task's own writes from others' (its Run or author in the History line)?

## History

- 2026-12-04T08:27:55.084992100Z r1 agent:meta ticket create content — created
