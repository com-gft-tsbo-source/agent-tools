---
id: TICKET-01MB33W8RHV7GGT5XGQSA0CR9H
handle: TICKET-0196
type: ticket
title: The human's report after an Agent's approval
status: resolved
revision: 3
created: 2026-12-30T09:18:10.709249464Z
updated: 2026-12-30T19:27:11.135027020Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYG025136B6ST4NT1RJ
    rel: amends
    handle: TICKET-0065
kind: grilling
gist: a Review Report already linked to its Task by `review submit` no longer counts
  as open, so the human's own report after an Agent's approval works at once
resolved: 2026-12-30T19:27:11.130557377Z
---
# The human's report after an Agent's approval

## Question

Under review: agent+human the Agent's approving Review Report stays in review after at-task review submit has linked it, since an Agent may not approve it. The human's at-review create for the same Task is then refused (exit 4, the Task already has an open Review Report) until they run at-review approve on the Agent's report, which the message does not say. Should a Review Report already linked to its Task still count as open, or how else does the human get to their own report in one step? Found in the Preflight of T-0146, whose Prompt review-task uses a supersedes ref for an Agent's second report; blocks nothing.

## Resolution

Decided with the human on 2026-12-30 in the Detailing of P7 (T-0136, its Clarifications hold the questions); built in P7. Amends [Detailing the human Frontends](TICKET-0065-detailing-the-human-frontends.md) (a Task has one open Review Report).

1. A Review Report that `at-task review submit` has linked to its Task no longer counts as open for the rule that a Task has one open Review Report, neither in `at-review create` nor in the check of `at-doc`'s writes and `lint`.
2. So under `review: agent+human` the human's `at-review create` works at once after the Agent's approval; the Agent's report stays in `review` and is not approved for it.
3. A report not yet linked still counts as open and is superseded as before.

## History

- 2026-12-30T09:18:10.650742485Z r1 agent:coder ticket create content — created
- 2026-12-30T19:27:09.951124453Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T19:27:11.130955656Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
