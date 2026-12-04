---
id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
handle: TICKET-0137
type: ticket
title: A Task's own writes and its Preflight Pin
status: resolved
revision: 3
created: 2026-12-04T08:27:55.161571500Z
updated: 2026-12-04T09:36:09.653739600Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
kind: grilling
gist: 'A Task''s own writes and its Preflight Pin: a change made by one of the Task''s
  own Runs does not make its Pin stale; finish takes the new revision into the Pin.'
resolved: 2026-12-04T09:36:09.645126500Z
---
# A Task's own writes and its Preflight Pin

## Question

When a Task's own Run changes one of its input Documents or tickets (T-0076 changed TICKET-0126, an input, in its migration), the next start sees a stale Preflight Pin and runs the Preflight again, a further Run each time (P3 review finding 21). Should the Pin ignore a change the Task's own Run made, and if so, how does it tell the Task's own writes from others' (its Run or author in the History line)?

## Resolution

Decided with the human on 2026-12-04 while detailing P3b (T-0079), see [Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md); built in P4. Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 4.

1. A change of a pinned Document or ticket whose History line carries a `run` of one of the Task's own Runs (Preflight or Execute) does not make the Pin stale.
2. `finish` takes the revision such a Run wrote into the Pin.
3. A change without a `run`, or from another Run, still counts, so a hand edit during the Task's Run is still seen.

## History

- 2026-12-04T08:27:55.084992100Z r1 agent:meta ticket create content — created
- 2026-12-04T09:36:08.732136000Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:36:09.646801900Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
