---
id: TICKET-01MB9HF02VVR4Z6AGD9WDJJKYS
handle: TICKET-0226
type: ticket
title: Amending tickets in the Preflight Pin
status: resolved
revision: 3
created: 2027-01-01T21:11:02.494586101Z
updated: 2027-01-01T21:11:04.925871787Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: amends
    handle: TICKET-0149
  - id: TICKET-01MB9FNN289HZBFMDC2YBCMX4R
    rel: amends
    handle: TICKET-0225
kind: grilling
gist: The Preflight Pin holds each resolved amending ticket on a tool-owned ref `amended-by`
  under the policy `v3`; an older Pin is stale only for one resolved after its Preflight;
  one the Pin covers as an input or through `awaits` counts as known.
resolved: 2027-01-01T21:11:04.920491595Z
---
# Amending tickets in the Preflight Pin

## Question

How does the Preflight Pin hold the resolved tickets that amend an input of its Task?

Raised in the Preflight of T-0190. [Open tickets that amend a Task's inputs](TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) item 9 makes them a precondition and leaves open:

- where the Pin keeps them, since [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) item 7 knows only `input`, `detailed-by` and `awaits`;
- by which rules a Pin written before, which holds none of them, is read;
- how a ticket decided in the Task's own Preflight is recognised when the session has no Run handle, so that no History line names the Run.

## Resolution

Settled with the human in the Preflight of T-0190, which builds it. Amends [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) (items 7 and 10) and [Open tickets that amend a Task's inputs](TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) (item 9).

1. **The ref**: a new tool-owned Task rel `amended-by` (targets: `ticket`), a Materialized Reference like `detailed-by`, one per resolved ticket that directly amends an input in the sense of TICKET-0225 item 1, with its Pin `pins.preflight`. The Preflight's `finish` writes it under the new comparison rules `v3`; a resolved amending ticket without one makes the Pin stale. Rejected: only a point in time, which would miss a ticket resolved earlier on another branch and merged afterwards.
2. **Older Pins**: under `v1` and `v2` only an amending ticket resolved after the Preflight that wrote the Pin makes it stale. The next Preflight writes `v3`; there is no migration. Read strictly, every open Task with an amended input would go back to its Preflight once, for tickets resolved long ago.
3. **A ticket of the Task's own session**: an amending ticket the Pin already covers as an input or through `awaits` counts as known. The Prompt `preflight-task` tells the Agent to add a decision ticket it resolved, when it amends an input, to the Task's inputs, as it does for a Detail ticket. In an Execute session without a Run the gap stays: when rework follows, the Task gets one extra Preflight.

## History

- 2027-01-01T21:11:02.432666910Z r1 agent:coder ticket create content — created
- 2027-01-01T21:11:03.700356094Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2027-01-01T21:11:04.920858356Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
