---
id: TICKET-01M8VM5J7HD1YW3AGV4VTZHJ6V
handle: TICKET-0129
type: ticket
title: 'Detailing T-0071: the Preflight Pin'
status: resolved
revision: 4
created: 2026-12-02T14:57:33.427783400Z
updated: 2026-12-03T13:21:03.090223600Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: detail
gist: 'Detailing T-0071: T-0071 pins the inputs only; T-0073 adds the awaits tickets
  to the Pin''s refs, checked as input tickets are.'
resolved: 2026-12-02T14:57:43.489245200Z
tasks:
  - T-0071
  - T-0073
---
# Detailing T-0071: the Preflight Pin

## Question

How T-0071 builds the Preflight Pin of TICKET-0120 items 4, 5 and 7 where TICKET-0122 item 4 puts the awaits tickets into the Pin, while awaits only comes with T-0073.

## Resolution

Grilled with the human on 2026-12-02 (Task T-0071, purpose detail; not recorded, as a Task's session is not). Details the Tasks T-0071 and T-0073 of Group `p3`. Like [Detailing T-0070](TICKET-0128-detailing-t-0070-the-preflight-block-and.md), this is a `grilling` ticket "Detailing …" as the Detail step of `CLAUDE.md` still says, and T-0076 migrates it with the others. It reads [Detailing P3](TICKET-0122-detailing-p3.md) item 4 without amending it. The points that concern T-0071 alone are in its description.

1. **The `awaits` tickets in the Pin**: T-0071 pins the Task's revision, its `id` inputs and the Documents and tickets its input globs match; it knows no `awaits`. T-0073 adds the Task's `awaits` tickets to the Pin's `refs` when `finish` writes it, so a resolution makes the Pin stale as 0122 item 4 says; a ticket pinned there is checked as an input ticket is (its revision moved and a `content` History entry since the pinned revision).

## History

- 2026-12-02T14:57:33.374888100Z r1 agent:meta ticket create content — created
- 2026-12-02T14:57:42.474258700Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-02T14:57:43.493805800Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
- 2026-12-03T13:21:03.082214300Z r4 agent:meta ticket update content {kind, tasks} — updated
