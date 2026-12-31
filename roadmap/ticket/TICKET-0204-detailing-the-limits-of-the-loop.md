---
id: TICKET-01MB4RF509MBRXRCK4VNFC9KF4
handle: TICKET-0204
type: ticket
title: Detailing the limits of the loop
status: resolved
revision: 3
created: 2026-12-31T00:37:15.404915898Z
updated: 2026-12-31T00:37:32.243628992Z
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
gist: The limits are checked before each Run, after the stops of `next`; what each
  measures; the causes `max-runs`, `max-duration`, `max-cost-usd`, `totals.runs-without-cost`
  and `group` in `stopped`
resolved: 2026-12-31T00:37:32.238845609Z
session: detailing
---
# Detailing the limits of the loop

## Question

When are the limits of `at-prompt-runner loop` checked, what do they measure, and which fields do they and `--group` add to the `stopped` event?

## Resolution

Settled by the Agent in the Preflight of T-0163 (its Clarifications C2 and C3 hold the questions). Pins down items 5, 6 and 8 of [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md), without amending them.

1. **When a limit is checked**: once `next` has handed out a step that needs a Run, before that Run starts. A stop of `next`, a Group to create, an interruption and a step repeated too often come first; an approval is no Run and is still given at a limit. [agent]
2. **What is measured**: `max-runs` counts every Run held in this call, failed, review and ticket Runs included; `max-duration` is compared with `totals.duration-ms`, `max-cost-usd` with `totals.cost-usd`. A limit is reached at its value. The first one reached, in the order `max-runs`, `max-duration`, `max-cost-usd`, gives the exit code. [agent]
3. **The `stopped` event at a limit**: `cause` is the name of the limit, `detail` names its value and the step that was not started. [agent]
4. **Runs without a cost**: `totals` always has `runs-without-cost`, the number of Runs whose `run-ended` has no `cost-usd`, Command Tasks included. [agent]
5. **One Group**: with `--group` the data of `stopped` has `group`, the key of the Group. An item of `waiting-for-human` may then be a ticket with `driver: agent`. [agent]

## History

- 2026-12-31T00:37:15.341430826Z r1 agent:coder ticket create content — created
- 2026-12-31T00:37:29.900505109Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T00:37:32.239224978Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
