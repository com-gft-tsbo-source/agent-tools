---
id: TICKET-01M8Y12DJW3VKP72SAEEZ0KG15
handle: TICKET-0136
type: ticket
title: A Detail ticket detailing a migrated ticket
status: resolved
revision: 3
created: 2026-12-03T13:21:30.741209200Z
updated: 2026-12-03T13:24:19.620671900Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: TICKET-0126 stays grilling, so TICKET-0135's details ref stays valid; no Tool
  change.
resolved: 2026-12-03T13:24:19.609669000Z
---
# A Detail ticket detailing a migrated ticket

## Question

T-0076 migrated TICKET-0126 to kind detail. TICKET-0135, a Detail ticket resolved in T-0076's own Preflight, carries 'details TICKET-0126', which at-roadmap lint now reports as an error (details must point at a decision ticket). 0135 is a resolved detail ticket, so ticket update refuses to change its refs, and hand edits are ruled out. Should T-0076 leave TICKET-0126 as grilling (reverting its migration), should ticket update also let a resolved Detail ticket's details refs be rewritten during the migration (a coder change, like T-0083), or should 0135's ref be dropped some other way? 0126 has no amends, so the transitive rule of T-0076 leaves nothing to point 0135 at; 0135 already details 0116, which 0126 pins down.

## Resolution

Decided by the human on 2026-12-03, answering T-0076's Blocker B1. No new term, no ADR.

1. **TICKET-0126 stays `grilling`**: T-0076 undoes its migration, so TICKET-0135's `details` ref to it points at a decision ticket again and `at-roadmap lint` is clean. Its Resolution and gist stay verbatim.
2. **No Tool change**: `ticket update` gets no way to rewrite the refs of a resolved Detail ticket.

## History

- 2026-12-03T13:21:30.674429700Z r1 agent:meta ticket create content — created
- 2026-12-03T13:24:18.449682900Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-03T13:24:19.613622100Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
