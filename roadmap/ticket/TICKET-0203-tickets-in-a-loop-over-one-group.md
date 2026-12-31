---
id: TICKET-01MB4RF3QKGZ4JM7QV97GKS0AN
handle: TICKET-0203
type: ticket
title: Tickets in a loop over one Group
status: resolved
revision: 3
created: 2026-12-31T00:37:14.102638911Z
updated: 2026-12-31T00:37:31.036501034Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: amends
    handle: TICKET-0197
kind: grilling
gist: '`loop --group <key>` starts no ticket: one that concerns the Group is listed
  in `waiting-for-human` with its driver (exit 10); a finished Group stops it with
  exit 11 without a look at the Plan or the Roadmap'
resolved: 2026-12-31T00:37:31.029292090Z
decided-by: agent
---
# Tickets in a loop over one Group

## Question

What does `at-prompt-runner loop --group <key>` do with a roadmap ticket that concerns a Task of the Group, which `next` hands out to an Agent, and what once the Group is finished?

## Resolution

Decided by the Agent in the Preflight of T-0163 (its Clarification C1 holds the question); built in T-0163. Fills a gap in [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md) item 8.

1. **No ticket is started** with `--group`: a ticket belongs to no Group, and the loop starts nothing outside its Group. A ticket that a Task of the Group awaits or an input glob of it matches, or that an open Blocker names, is listed in `waiting-for-human` (exit 10) with why it concerns the Task and with its real `driver`; one an Agent drives is run with `run --ticket` or by a loop without `--group`.
2. **Only claimed tickets left**: the loop stops with exit 14, as `next` does.
3. **A finished Group** stops the loop with exit 11. Neither the next Group of the Transformation Plan nor the frontier or the Maps are looked at.

## History

- 2026-12-31T00:37:14.039570042Z r1 agent:coder ticket create content — created
- 2026-12-31T00:37:28.752724424Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T00:37:31.029658828Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
