---
id: TICKET-01M8XX5TRRK1G0XNH8A7847R5S
handle: TICKET-0134
type: ticket
title: A Detail ticket naming a Task as a precondition
status: resolved
revision: 3
created: 2026-12-03T12:13:28.246507200Z
updated: 2026-12-04T09:36:07.880378300Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
kind: grilling
gist: 'A Detail ticket naming a Task joins its Preflight Pin: a new one or a content
  change of one makes the Pin stale; the Preflight no longer asks for at-task preflight.'
resolved: 2026-12-04T09:36:07.870362700Z
---
# A Detail ticket naming a Task as a precondition

## Question

A new Detail ticket that names a Task in its tasks makes the Task's Preflight Pin stale only when an input glob of the Task matches it (TICKET-0120 item 4), so an open Task with a valid Pin never picks it up in a new Preflight. Should a Detail ticket naming a Task count as a precondition of its Pin, so at-task next and start send the Task to draft? Until then the Preflight asks the human for ! at-task preflight on each such open Task. Raised in the Preflight of T-0075; non-blocking.

## Resolution

Decided with the human on 2026-12-04 while detailing P3b (T-0079), see [Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md); built in P4. Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 4.

1. Every Detail ticket that names the Task in `tasks` is a precondition of its Preflight Pin: its revision is in the Pin's `refs`.
2. A new Detail ticket naming the Task, or a content change of one in the Pin, makes the Pin stale, so `next` and `start` send an `open` Task to `draft`.
3. The Preflight Prompt (`preflight-task`) no longer asks the human for `at-task preflight` on the other Tasks a Detail ticket names.

## History

- 2026-12-03T12:13:28.176374900Z r1 agent:meta ticket create content — created
- 2026-12-04T09:36:06.983491500Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:36:07.872369800Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
