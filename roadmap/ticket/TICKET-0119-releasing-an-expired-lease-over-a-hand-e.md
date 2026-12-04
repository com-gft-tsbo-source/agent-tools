---
id: TICKET-01M8RYNS45R8J9HE0V2YZCAA8K
handle: TICKET-0119
type: ticket
title: Releasing an expired Lease over a hand edit
status: resolved
revision: 3
created: 2026-12-01T14:03:27.262983900Z
updated: 2026-12-04T09:36:04.355518500Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'Releasing an expired Lease over a hand edit: the automatic release skips such
  a ticket, reports it under skipped and lint names it; only an explicit release frees
  it.'
resolved: 2026-12-04T09:36:04.345418700Z
---
# Releasing an expired Lease over a hand edit

## Question

`Claims.releaseExpired()` calls `releaseNow` without `refuseToolFieldEdits`, so `frontier`, `next`, `claim` and `recover` release an expired Lease over a hand edit of Tool fields: the gap [Detailing the written-record fix](TICKET-0110-detailing-the-written-record-fix.md) item 4 closed for `log` and `release`. Should the automatic release refuse such a ticket, skip it or report it? Raised by the [P2b review](../../architecture/roadmap/reviews/phase-2b-review.md), finding 5, deferred to P3 ([Detailing the P2b closing](TICKET-0118-detailing-the-p2b-closing.md) item 5).

## Resolution

Decided with the human on 2026-12-04 while detailing P3b (T-0079), see [Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md); built in P4.

1. The automatic release of expired Leases in `frontier`, `next`, `claim` and `recover` skips a ticket whose Tool fields were edited by hand and leaves its Lease as it is.
2. The command's output names each such ticket under `skipped` with the reason; the command itself goes on.
3. `at-roadmap lint` reports it.
4. Only an explicit `release`, after the hand edit is fixed, frees it, as [Detailing the written-record fix](TICKET-0110-detailing-the-written-record-fix.md) item 4 decides for `release`.

## History

- 2026-12-01T14:03:27.197638000Z r1 agent:meta — created
- 2026-12-04T09:36:03.501162800Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:36:04.355518500Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
