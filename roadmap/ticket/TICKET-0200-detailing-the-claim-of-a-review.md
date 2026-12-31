---
id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
handle: TICKET-0200
type: ticket
title: Detailing the claim of a review
status: resolved
revision: 3
created: 2026-12-30T23:32:01.922222564Z
updated: 2026-12-30T23:32:04.285411138Z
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
  - T-0160
  - T-0161
  - T-0162
  - T-0165
  - T-0166
gist: '`at-task review claim` takes the review of an `in-review` Task for a Run; the
  claimed review counts as running for `next`, `ready` and the overlap, ends with
  `review submit`, `blocker add` or `release`, and has its own attempts.'
resolved: 2026-12-30T23:32:04.278802632Z
session: detailing
---
# Detailing the claim of a review

## Question

How does a Run claim the review of an in-review Task in at-task: the command, its refusals, what next and ready answer meanwhile, what ends the claim, and how the attempts count?

## Resolution

Settled by the Agent in the Preflight of T-0160 (its Clarifications C1 to C5 hold the questions). Pins down item 3 and the last rule of item 13 of [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md) for `at-task`, without amending them.

1. **The command**: `at-task review claim <task> --revision <n> --run <Run> [--lease-minutes <m>]`. `--run` is required; the Lease lasts `task.lease-minutes` by default. It is no Agent Command: the prompt-runner calls it, as it calls `release`. It writes `run`, `started` and `lease-until` and a lifecycle line `review claim`; the status stays `in-review`, and no `run-mode` is recorded. [agent]
2. **Refusals**: exit 4 when a Run already holds the review or the revision is stale; exit 5 when the Task is not `in-review`, its review is the human's ([Detailing which reviews an Agent does](TICKET-0190-detailing-which-reviews-an-agent-does.md)), a Quality check is pending, a Blocker is open, its Group is disabled, or its outputs overlap with those of a running Task. Expired Leases are released first. [agent]
3. **A claimed review counts as a running Task**: `next` stops with exit 14 and names it in `running`, `next --group` only when it is of that Group; `ready` hands out the Tasks whose outputs do not overlap with it, and stops with exit 14 when there are none. `next` hands out no review whose outputs overlap with those of a running Task of another Group: it goes on, and when nothing else is left lists the Task as kind `waiting` with `waits-for`. [agent]
4. **The end of the claim**: `review submit` takes `--run`, by default `common.run`; another Run than the holder is refused with exit 4, a caller without a Run is accepted and ends the claim. `blocker add` and `cancel` end it, `redo` releases it first as aborted, `quality-check` is refused with exit 5 while it is held. `release` and an expired Lease leave the Task `in-review`, and the review is due again. [agent]
5. **Attempts**: the review counts on the Task's `attempts`, from 0: every successful `finish` of Execute, `review request` and `review submit` set it to 0 ([Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 6). A Blocker raised above the limit leaves the Task `in-review`. [agent]

## History

- 2026-12-30T23:32:01.859453021Z r1 agent:coder ticket create content — created
- 2026-12-30T23:32:03.053102732Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-30T23:32:04.279218945Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
