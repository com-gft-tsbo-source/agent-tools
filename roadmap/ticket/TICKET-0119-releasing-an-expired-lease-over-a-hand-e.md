---
id: TICKET-01M8RYNS45R8J9HE0V2YZCAA8K
handle: TICKET-0119
type: ticket
title: Releasing an expired Lease over a hand edit
status: open
revision: 1
created: 2026-12-01T14:03:27.262983900Z
updated: 2026-12-01T14:03:27.262983900Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# Releasing an expired Lease over a hand edit

## Question

`Claims.releaseExpired()` calls `releaseNow` without `refuseToolFieldEdits`, so `frontier`, `next`, `claim` and `recover` release an expired Lease over a hand edit of Tool fields: the gap [Detailing the written-record fix](TICKET-0110-detailing-the-written-record-fix.md) item 4 closed for `log` and `release`. Should the automatic release refuse such a ticket, skip it or report it? Raised by the [P2b review](../../architecture/roadmap/reviews/phase-2b-review.md), finding 5, deferred to P3 ([Detailing the P2b closing](TICKET-0118-detailing-the-p2b-closing.md) item 5).

## History

- 2026-12-01T14:03:27.197638000Z r1 agent:meta — created
