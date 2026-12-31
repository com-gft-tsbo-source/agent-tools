---
id: TICKET-01MB4WQ3KD6RVBHDH78DFCK69B
handle: TICKET-0206
type: ticket
title: Detailing the set at-task ready returns
status: resolved
revision: 3
created: 2026-12-31T01:51:30.417523820Z
updated: 2026-12-31T01:51:33.354583127Z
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
  - T-0165
  - T-0166
gist: 'Everything `at-task ready` returns can start at once: approvals and reviews
  with `action` first; a review counts like a Run, an approval does not; a Task whose
  Execute Run has no declared outputs is returned only alone'
resolved: 2026-12-31T01:51:33.350039788Z
session: detailing
---
# Detailing the set at-task ready returns

## Question

Which approvals, reviews and Tasks does `at-task ready` return together, so that Parallel Mode can start everything it returns at once?

## Resolution

Settled by the Agent in the Preflight of T-0165 (its Clarifications C1 to C3 hold the questions). Pins down items 11 and 13 of [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md) for `at-task ready`, without amending them, and adds to [Detailing the claim of a review](TICKET-0200-detailing-the-claim-of-a-review.md).

1. **One set**: everything `ready` returns can be started at once. First come the approvals and reviews an Agent may do, with `action: approve` or `action: review`, then the Ready Tasks without `action`, both in Planned Order. [agent]
2. **A review counts like a Run**: its Task's outputs belong to the set, so a review or Ready Task whose outputs overlap with those of one before it is left out. A claimed review is not returned. [agent]
3. **An Execute Run without declared outputs** is held back, not marked: `ready` returns its Task only while no other Run is active and no other one is in the set before it, and then returns no other Run beside it. While it is active, `ready` returns no other Run. Its Preflight Run and Quality check follow the ordinary rules. What is left out is skipped, so later Tasks may run before it. [agent]
4. **An approval is no Run**: it takes no outputs, holds nothing back and is never held back. [agent]
5. **`ready --group <key>`** has the exit codes of `next --group`: 14 only for a running Task or claimed review of the Group, 11 when nothing of it is left, else 10. A Task of the Group held back by a Run of another Group is listed as kind `waiting` with `waits-for`, for item 3 as for overlapping outputs. [agent]

## History

- 2026-12-31T01:51:30.354485460Z r1 agent:coder ticket create content — created
- 2026-12-31T01:51:32.158985141Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T01:51:33.350415027Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
