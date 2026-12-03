---
id: TICKET-01M8XX5TRRK1G0XNH8A7847R5S
handle: TICKET-0134
type: ticket
title: A Detail ticket naming a Task as a precondition
status: open
revision: 1
created: 2026-12-03T12:13:28.246507200Z
updated: 2026-12-03T12:13:28.246507200Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
kind: grilling
---
# A Detail ticket naming a Task as a precondition

## Question

A new Detail ticket that names a Task in its tasks makes the Task's Preflight Pin stale only when an input glob of the Task matches it (TICKET-0120 item 4), so an open Task with a valid Pin never picks it up in a new Preflight. Should a Detail ticket naming a Task count as a precondition of its Pin, so at-task next and start send the Task to draft? Until then the Preflight asks the human for ! at-task preflight on each such open Task. Raised in the Preflight of T-0075; non-blocking.

## History

- 2026-12-03T12:13:28.176374900Z r1 agent:meta ticket create content — created
