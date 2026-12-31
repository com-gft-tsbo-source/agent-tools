---
id: TICKET-01MB4T1KX0F6MRE1MNZTQ4BRAC
handle: TICKET-0205
type: ticket
title: Detailing the stop event for the Stop Summary
status: resolved
revision: 3
created: 2026-12-31T01:04:49.059494903Z
updated: 2026-12-31T01:04:51.346344870Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: details
    handle: TICKET-0197
kind: detail
tasks:
  - T-0164
  - T-0166
gist: For the Stop Summary, a Task's item of `waiting-for-human` has `task-status`
  and `waits-for`, and `stopped` has `summary` or `warnings`
resolved: 2026-12-31T01:04:51.341412207Z
session: detailing
---
# Detailing the stop event for the Stop Summary

## Question

Which fields does the `stopped` event of `at-prompt-runner loop` get for the Stop Summary?

## Resolution

Settled by the Agent in the Preflight of T-0164 (its Clarifications C1 and C4 hold the questions). Pins down items 6 and 7 of [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md), without amending them, and adds to [Detailing the events of the loop](TICKET-0202-detailing-the-events-of-the-loop.md).

1. **An item of `waiting-for-human`** for a Task has `task-status` (`draft`, `awaiting-approval`, `awaiting-human` or `in-review`, as `at-task next` reports it; none for a Blocker) and `waits-for`, the Handles of the Tasks outside the Group it waits for, in `next` as well as in `loop`. [agent]
2. **The data of `stopped`** has `summary`, the path `runs/stop-summary.md`. When the file could not be written it has `warnings`, a list with the reason, in its place; the exit code stays. [agent]
3. **An error** that ends the loop also writes the Stop Summary, with the cause `error`; its problem does not name the file. A call refused before the loop starts leaves the file alone. [agent]

## History

- 2026-12-31T01:04:48.999539032Z r1 agent:coder ticket create content — created
- 2026-12-31T01:04:50.192217671Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T01:04:51.341788373Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
