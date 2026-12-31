---
id: TICKET-01MB4Q90129QXBNSSTZ92D6XH2
handle: TICKET-0202
type: ticket
title: Detailing the events of the loop
status: resolved
revision: 3
created: 2026-12-31T00:16:25.126814075Z
updated: 2026-12-31T00:16:27.470810479Z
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
  - T-0163
  - T-0164
  - T-0166
gist: 'The fields of the loop''s events: `run-started`, `run-ended`, `approved` and
  `stopped` with `cause`, `detail`, `next`''s own data, `runs` and `totals`'
resolved: 2026-12-31T00:16:27.464882696Z
session: detailing
---
# Detailing the events of the loop

## Question

Which fields do the events of `at-prompt-runner loop` have, on which the limits, the Stop Summary and Parallel Mode build?

## Resolution

Settled by the Agent in the Preflight of T-0162 (its Clarifications C3 and C6 hold the questions). Pins down item 6 of [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md), without amending it.

1. **The Runs**: `run-started` has `run`, `task` or `ticket`, `stage` (not for a ticket) and `title`. `run-ended` has what `run` answers, plus `title`, `duration-ms`, and `tokens` and `cost-usd` when they are reported. [agent]
2. **The approval**: `approved` has `task`, `title` and `task-status`. [agent]
3. **The stop**: beside the `reason` of every `stopped` event, its data has `cause` (`next`, `group`, `aborted-run`, `repeated`, `refused`, `interrupted`; the limits add theirs), `detail` (one sentence), what `next` reported just as it prints it (`waiting-for-human`, `running`, `claimed`, …), `runs` (the data of each `run-ended`) and `totals` (`runs`, `duration-ms`, `tokens`, `cost-usd`). A Group to create is the one item of `waiting-for-human`, with `driver: human`. [agent]
4. **The time**: `totals.duration-ms` is how long the loop ran, not the sum of its Runs. [agent]
5. **An error** that ends the loop has `runs` and `totals` in its problem too. [agent]
6. **Tests**: the argument of the `stub` adapter may be a directory, in which the stub replays `<Run>.json`, else `default.json`. [agent]

## History

- 2026-12-31T00:16:25.080638566Z r1 agent:coder ticket create content — created
- 2026-12-31T00:16:26.258784093Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T00:16:27.465520454Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
