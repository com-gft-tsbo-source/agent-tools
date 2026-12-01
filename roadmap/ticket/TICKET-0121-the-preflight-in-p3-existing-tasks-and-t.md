---
id: TICKET-01M8S45QKDXVXCCJXP4VT5YXMB
handle: TICKET-0121
type: ticket
title: 'The Preflight in P3: existing Tasks and the block'
status: resolved
revision: 3
created: 2026-12-01T15:39:32.864424100Z
updated: 2026-12-01T15:45:53.077377100Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: amends
    handle: TICKET-0080
kind: grilling
gist: An open Task without a Preflight Pin counts as never preflighted (the default
  is resolved on read); the P3 block is {template, role, approve}, always goes to
  P3b; approve releases a draft only when it has no Preflight.
resolved: 2026-12-01T15:45:53.067652000Z
---
# The Preflight in P3: existing Tasks and the block

## Question

Raised while detailing P3: TICKET-0120 item 1 says a Task with a prompt is created as draft, but not what happens to an open Task created before the Preflight existed; and which fields of the Preflight block of TICKET-0033 and TICKET-0080 P3 builds, above all always.

## Resolution

Grilled with the human on 2026-12-01 while detailing P3 (Group `p3`; the session is recorded in T-0065). Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 1 and 3 and [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) items 2 and 3. No new term. Built by T-0069, T-0070, T-0071 and T-0072.

1. **Tasks that exist before the Preflight**: the default of 0120 item 1 is resolved when a Task is read, not only on create. An `open` Task with a prompt that has no `preflight: none` and no Preflight Pin counts as never preflighted: `next` and `start` move it to `draft` with `stage: preflight`. `in-progress`, `in-review` and `done` Tasks stay untouched. So the remaining Tasks of P3 go through the Preflight themselves once it exists.
2. **The Preflight block in P3** is `{template, role, approve}`. The field `always` of 0033 item 2 and 0080 item 3 is not built in P3: the Preflight Pin of 0120 item 5 decides when a Preflight runs again. `always` goes to P3b together with the Quality check, whose `always` is unchanged. In P3 the Preflight grills the human in the session (0120 item 10), not through `consult`; Consult Levels (0080 item 7) and `awaiting-human` stay in P3b.
3. **`approve` and a draft without a Preflight**: 0120 item 3 (`approve` releases no draft) applies to a draft that has a Preflight. A draft whose Task has none (`preflight: none`, made with `create --draft`) is released by the human with `approve`, as 0080 item 2 says; otherwise it could never leave `draft`.

## History

- 2026-12-01T15:39:32.809069100Z r1 agent:meta — created
- 2026-12-01T15:45:45.204799000Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T15:45:53.074026100Z r3 agent:meta [claimed → resolved] — resolved
