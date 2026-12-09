---
id: TICKET-01M9D9808ZCFKPS68WB822EKAH
handle: TICKET-0153
type: ticket
title: No ordinary Pin on a Materialized Reference
status: resolved
revision: 3
created: 2026-12-09T11:32:58.815655700Z
updated: 2026-12-09T11:33:09.194386800Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: amends
    handle: TICKET-0149
kind: grilling
gist: The store stamps no ordinary Pin on a ref of a tool-owned rel (input, detailed-by);
  an ordinary Pin on the same target sits on a manual ref of another rel.
resolved: 2026-12-09T11:33:09.180506000Z
---
# No ordinary Pin on a Materialized Reference

## Question

Does the store stamp an ordinary Pin (refs[].revision) on a ref of a tool-owned rel (input, detailed-by) whose target is a draft, as it does on any new ref to a draft?

## Resolution

Grilled with the human on 2026-12-09 in the Preflight of T-0115 (Keep the Preflight Pin in refs). Fills a gap in [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) item 11, which leaves open whether the store's stamping of an ordinary Pin applies to Materialized References.

1. **No ordinary Pin on a tool-owned rel**: the store never stamps `revision` on a ref of a tool-owned rel (`input`, `detailed-by`), not even when its target is a draft. A Materialized Reference is the Preflight's observation, kept in `pins.preflight`; an ordinary Pin on it would be dropped or carried over by every Preflight and would make writes and `lint` report stale ordinary Pins on Tasks whose draft inputs move, a change of behaviour item 2 rules out.
2. **An ordinary Pin on the same target** stays possible on a manual ref of another rel; that is the case of a Preflight Pin and an ordinary Pin on one target, which must not overwrite each other. The rest of item 11 stays: `common` validates `pins.<context>` syntactically only, and the stale-Pin reporting of writes and `lint` stays on `revision`.
3. Implemented by T-0115, in `common` beside the Task's own work, with a test.

## History

- 2026-12-09T11:32:58.740559200Z r1 agent:coder ticket create content — created
- 2026-12-09T11:33:07.982573600Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-09T11:33:09.186560800Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
