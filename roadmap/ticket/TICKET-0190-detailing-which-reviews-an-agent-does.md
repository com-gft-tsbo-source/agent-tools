---
id: TICKET-01MB1F5GFKNZCQ5WT8504NWWPY
handle: TICKET-0190
type: ticket
title: Detailing which reviews an Agent does
status: resolved
revision: 3
created: 2026-12-29T17:56:58.999895085Z
updated: 2026-12-29T17:57:01.746090425Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: details
    handle: TICKET-0184
kind: detail
tasks:
  - T-0143
  - T-0146
gist: 'A review is an Agent''s step whenever `review submit` accepts an Agent''s approval:
  always without the human, with them under `review: agent` and under `agent+human`
  until an Agent approved; `next` and `review-task` follow the same rule.'
resolved: 2026-12-29T17:57:01.739641454Z
---
# Detailing which reviews an Agent does

## Question

Under which Interaction Modes and stored `review` values is the review of an `in-review` Task an Agent's step, for `at-task next` ([Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 11) and for the Prompt `review-task` (item 14)?

## Resolution

Settled with the human on 2026-12-29 in the Preflight of T-0143. Pins down [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) items 11 and 14, without amending them.

1. **An Agent's step is what `at-task` accepts from an Agent**: the review of an `in-review` Task is an Agent's step whenever `review submit` would accept an Agent's approving Review Report, in any mode. Without the human that is every review. With the human it is a stored `review: agent`, and `agent+human` until an Agent has approved; after that, and for `review: human`, it is the human's.
2. **A pending Quality check comes first**: while one a human asked for is pending or running, the review is nobody's step yet, since `review submit` waits for it.
3. **One rule for both**: `at-task next` hands out `action: review` by it (T-0143), and `at-template render --task` picks `review-task` by it (T-0146). "With the human, everything stays as it was" in item 11 is about the steps the human does.

## History

- 2026-12-29T17:56:58.928981426Z r1 agent:coder ticket create content — created
- 2026-12-29T17:57:00.375205146Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-29T17:57:01.740040527Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
