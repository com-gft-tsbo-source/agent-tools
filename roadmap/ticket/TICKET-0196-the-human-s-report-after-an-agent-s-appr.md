---
id: TICKET-01MB33W8RHV7GGT5XGQSA0CR9H
handle: TICKET-0196
type: ticket
title: The human's report after an Agent's approval
status: open
revision: 1
created: 2026-12-30T09:18:10.709249464Z
updated: 2026-12-30T09:18:10.709249464Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# The human's report after an Agent's approval

## Question

Under review: agent+human the Agent's approving Review Report stays in review after at-task review submit has linked it, since an Agent may not approve it. The human's at-review create for the same Task is then refused (exit 4, the Task already has an open Review Report) until they run at-review approve on the Agent's report, which the message does not say. Should a Review Report already linked to its Task still count as open, or how else does the human get to their own report in one step? Found in the Preflight of T-0146, whose Prompt review-task uses a supersedes ref for an Agent's second report; blocks nothing.

## History

- 2026-12-30T09:18:10.650742485Z r1 agent:coder ticket create content — created
